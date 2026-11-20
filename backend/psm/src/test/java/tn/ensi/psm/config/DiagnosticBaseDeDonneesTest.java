package tn.ensi.psm.config;

import org.junit.jupiter.api.Test;

import java.net.ServerSocket;

import static org.assertj.core.api.Assertions.assertThat;

class DiagnosticBaseDeDonneesTest {

    private static final String PARAMS = "?useSSL=false&allowPublicKeyRetrieval=true";

    @Test
    void referenceRailwayNonRemplacee() {
        assertThat(DiagnosticBaseDeDonnees.analyser("jdbc:mysql://${{Mysql.MYSQLHOST}}:3306/railway" + PARAMS))
                .startsWith("ÉCHEC").contains("nom du service MySQL", "EXACTEMENT");
    }

    @Test
    void referenceVide_aucunHote() {
        assertThat(DiagnosticBaseDeDonnees.analyser("jdbc:mysql://:/railway" + PARAMS))
                .startsWith("ÉCHEC").contains("aucun hôte");
    }

    @Test
    void adressePubliqueAvecPortPrive() {
        assertThat(DiagnosticBaseDeDonnees.analyser("jdbc:mysql://shuttle.proxy.rlwy.net:3306/railway" + PARAMS))
                .startsWith("ATTENTION").contains("PUBLIQUE");
    }

    @Test
    void hotePriveIntrouvable_autreProjetOuEnvironnement() {
        assertThat(DiagnosticBaseDeDonnees.analyser("jdbc:mysql://mysql-inexistant.railway.internal:3306/railway" + PARAMS))
                .startsWith("ÉCHEC").contains("introuvable", "MÊME projet");
    }

    @Test
    void portFerme() throws Exception {
        int port;
        try (ServerSocket s = new ServerSocket(0)) { port = s.getLocalPort(); }   // port libéré : plus personne n'écoute
        assertThat(DiagnosticBaseDeDonnees.analyser("jdbc:mysql://127.0.0.1:" + port + "/railway" + PARAMS))
                .startsWith("ÉCHEC").contains("impossible");
    }

    @Test
    void baseJoignable() throws Exception {
        try (ServerSocket s = new ServerSocket(0)) {
            assertThat(DiagnosticBaseDeDonnees.analyser("jdbc:mysql://127.0.0.1:" + s.getLocalPort() + "/railway" + PARAMS))
                    .startsWith("OK").contains("SPRING_DATASOURCE_USERNAME");
        }
    }

    @Test
    void identifiantsVides() {
        assertThat(DiagnosticBaseDeDonnees.connexion("jdbc:mysql://127.0.0.1:3306/railway", "", "x"))
                .startsWith("ÉCHEC").contains("USERNAME");
        assertThat(DiagnosticBaseDeDonnees.connexion("jdbc:mysql://127.0.0.1:3306/railway", "root", null))
                .startsWith("ÉCHEC").contains("PASSWORD");
    }

    @Test
    void serveurQuiAccepteMaisNeRepondPas_messageClair() throws Exception {
        try (ServerSocket muet = new ServerSocket(0)) {
            Thread accepte = new Thread(() -> { try { muet.accept(); } catch (Exception ignored) { } });
            accepte.setDaemon(true);
            accepte.start();
            String r = DiagnosticBaseDeDonnees.connexion("jdbc:mysql://127.0.0.1:" + muet.getLocalPort() + "/railway" + PARAMS,
                    "root", "secret-mdp");
            assertThat(r).startsWith("ÉCHEC MySQL").contains("ne termine pas la connexion").doesNotContain("secret-mdp");
        }
    }

    @Test
    void conseils() {
        assertThat(DiagnosticBaseDeDonnees.conseil("Access denied for user 'root'@'10.0.0.1'")).contains("MYSQLPASSWORD");
        assertThat(DiagnosticBaseDeDonnees.conseil("Unknown database 'psm_db'")).contains("MYSQLDATABASE");
        assertThat(DiagnosticBaseDeDonnees.conseil("Public Key Retrieval is not allowed")).contains("allowPublicKeyRetrieval");
    }

    @Test
    void motDePasseJamaisAffiche() {
        assertThat(DiagnosticBaseDeDonnees.analyser("mysql://root:secret@hote/railway?password=secret"))
                .doesNotContain("secret");
    }
}
