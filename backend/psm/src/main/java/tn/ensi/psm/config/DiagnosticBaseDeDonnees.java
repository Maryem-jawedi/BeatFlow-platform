package tn.ensi.psm.config;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Vérifie, AVANT le démarrage de Spring, que la base MySQL indiquée par SPRING_DATASOURCE_URL est joignable,
 * et écrit dans les logs un message clair sur la cause d'un échec (au lieu d'un simple
 * "Communications link failure" après plusieurs secondes).
 *
 * Ne fait rien en local : seulement quand la variable d'environnement SPRING_DATASOURCE_URL est définie
 * (Railway, VPS...). Ne bloque jamais le démarrage : c'est un diagnostic.
 */
public final class DiagnosticBaseDeDonnees {

    private static final int DELAI_MS = 5000;

    private DiagnosticBaseDeDonnees() { }

    public static void verifier() {
        String url = System.getenv("SPRING_DATASOURCE_URL");
        if (url == null || url.isBlank()) {
            return;
        }
        String reseau = analyser(url);
        System.out.println("[BASE] " + reseau);
        if (reseau.startsWith("OK")) {
            // Le réseau est bon : on tente une vraie connexion MySQL avec les identifiants configurés
            System.out.println("[BASE] " + connexion(url,
                    System.getenv("SPRING_DATASOURCE_USERNAME"), System.getenv("SPRING_DATASOURCE_PASSWORD")));
        }
    }

    /** Ouvre une vraie connexion JDBC (délais courts) et traduit l'erreur éventuelle en conseil clair */
    static String connexion(String url, String utilisateur, String motDePasse) {
        if (utilisateur == null || utilisateur.isBlank()) {
            return "ÉCHEC : SPRING_DATASOURCE_USERNAME est vide (référence ${{MySQL.MYSQLUSER}} à vérifier).";
        }
        if (motDePasse == null || motDePasse.isBlank()) {
            return "ÉCHEC : SPRING_DATASOURCE_PASSWORD est vide (référence ${{MySQL.MYSQLPASSWORD}} à vérifier).";
        }
        java.util.Properties p = new java.util.Properties();
        p.setProperty("user", utilisateur);
        p.setProperty("password", motDePasse);
        p.setProperty("connectTimeout", "5000");
        p.setProperty("socketTimeout", "10000");
        long debut = System.currentTimeMillis();
        try (java.sql.Connection c = java.sql.DriverManager.getConnection(url, p)) {
            var meta = c.getMetaData();
            return "OK : connexion MySQL réussie en " + (System.currentTimeMillis() - debut) + " ms (utilisateur "
                    + utilisateur + ", MySQL " + meta.getDatabaseProductVersion() + ", base " + c.getCatalog() + ").";
        } catch (Exception e) {
            String messages = chaine(e);
            return "ÉCHEC MySQL après " + (System.currentTimeMillis() - debut) + " ms (utilisateur " + utilisateur + ") : "
                    + messages + " → " + conseil(messages);
        }
    }

    private static String chaine(Throwable e) {
        StringBuilder sb = new StringBuilder();
        for (Throwable t = e; t != null && sb.length() < 600; t = t.getCause()) {
            if (!sb.isEmpty()) sb.append(" | cause : ");
            sb.append(t.getClass().getSimpleName()).append(": ").append(t.getMessage());
        }
        return sb.toString().replaceAll("\\s+", " ");
    }

    static String conseil(String m) {
        String t = m.toLowerCase(java.util.Locale.ROOT);
        if (t.contains("access denied")) return "utilisateur ou mot de passe refusé : utiliser ${{MySQL.MYSQLUSER}} et ${{MySQL.MYSQLPASSWORD}}.";
        if (t.contains("unknown database")) return "la base n'existe pas : utiliser ${{MySQL.MYSQLDATABASE}} (normalement « railway »).";
        if (t.contains("public key retrieval")) return "ajouter allowPublicKeyRetrieval=true dans SPRING_DATASOURCE_URL.";
        if (t.contains("no suitable driver")) return "SPRING_DATASOURCE_URL doit commencer par jdbc:mysql://.";
        if (t.contains("ssl") || t.contains("tls")) return "problème SSL : mettre useSSL=false&allowPublicKeyRetrieval=true dans l'URL.";
        if (t.contains("timed out") || t.contains("timeout") || t.contains("communications link failure"))
            return "le port répond mais MySQL ne termine pas la connexion : service MySQL surchargé ou en redémarrage "
                    + "(regarder les logs du service MySQL), ou paramètres de l'URL à revoir.";
        return "envoyer ce message pour diagnostic.";
    }

    /** Renvoie le diagnostic sous forme de texte (séparé pour pouvoir être testé) */
    static String analyser(String url) {
        if (url.contains("${{") || url.contains("${")) {
            return "ÉCHEC : SPRING_DATASOURCE_URL contient une référence non remplacée (" + masquer(url) + "). "
                    + "Dans Railway, le nom entre ${{ et . doit être EXACTEMENT le nom du service MySQL (ex. ${{MySQL.MYSQLHOST}}).";
        }
        if (!url.startsWith("jdbc:mysql://")) {
            return "ÉCHEC : SPRING_DATASOURCE_URL doit commencer par jdbc:mysql:// (reçu : " + masquer(url) + ").";
        }

        String hote;
        int port;
        try {
            URI uri = URI.create(url.substring("jdbc:".length()));
            hote = uri.getHost();
            port = uri.getPort() == -1 ? 3306 : uri.getPort();
        } catch (IllegalArgumentException e) {
            return "ÉCHEC : SPRING_DATASOURCE_URL est mal formée (" + masquer(url) + ") : " + e.getMessage();
        }
        if (hote == null || hote.isBlank()) {
            return "ÉCHEC : aucun hôte dans SPRING_DATASOURCE_URL (" + masquer(url) + "). "
                    + "La référence ${{MySQL.MYSQLHOST}} est probablement vide : vérifier le nom du service MySQL.";
        }

        String cible = hote + ":" + port;
        if (hote.endsWith(".rlwy.net") && port == 3306) {
            return "ATTENTION : " + cible + " est l'adresse PUBLIQUE de MySQL avec le port privé 3306. "
                    + "Utiliser ${{MySQL.MYSQLHOST}} et ${{MySQL.MYSQLPORT}} (réseau privé).";
        }

        InetAddress[] adresses;
        try {
            adresses = InetAddress.getAllByName(hote);
        } catch (UnknownHostException e) {
            return "ÉCHEC : l'hôte " + hote + " est introuvable (DNS). "
                    + (hote.endsWith(".railway.internal")
                        ? "Le réseau privé Railway ne fonctionne qu'entre services du MÊME projet ET du MÊME environnement : "
                          + "ajouter MySQL dans le projet/environnement de l'application."
                        : "Vérifier l'adresse de la base.");
        }
        String ips = Arrays.stream(adresses).map(InetAddress::getHostAddress).collect(Collectors.joining(", "));

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(hote, port), DELAI_MS);
            return "OK : " + cible + " (" + ips + ") répond. Si la connexion échoue encore, vérifier "
                    + "SPRING_DATASOURCE_USERNAME / SPRING_DATASOURCE_PASSWORD et le nom de la base.";
        } catch (SocketTimeoutException e) {
            return "ÉCHEC : " + cible + " (" + ips + ") ne répond pas après " + DELAI_MS / 1000 + " s. "
                    + "Le port est peut-être faux (en privé MySQL écoute sur ${{MySQL.MYSQLPORT}}, normalement 3306) "
                    + "ou le service MySQL n'est pas démarré.";
        } catch (Exception e) {
            return "ÉCHEC : connexion à " + cible + " (" + ips + ") impossible : " + e.getMessage()
                    + ". Vérifier que le service MySQL est démarré (onglet Deployments de MySQL).";
        }
    }

    /** N'affiche jamais un éventuel mot de passe passé dans l'URL */
    private static String masquer(String url) {
        return url.replaceAll("(?i)(password=)[^&]*", "$1***").replaceAll("//[^/@]+@", "//***@");
    }
}
