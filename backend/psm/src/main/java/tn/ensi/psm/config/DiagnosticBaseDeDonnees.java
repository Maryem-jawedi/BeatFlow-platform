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
        System.out.println("[BASE] " + analyser(url));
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
