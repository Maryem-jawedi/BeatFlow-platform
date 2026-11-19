package tn.ensi.psm;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Parcours complet : l'équipe dépose une version, l'artiste l'écoute, commente à 01:24 et l'approuve. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortailClientTest {

    private static final byte[] FAUX_AUDIO = new byte[]{'I', 'D', '3', 4, 0, 0, 0, 0, 0, 0, 1, 2, 3, 4, 5, 6};

    @Autowired
    private MockMvc mvc;

    private String extraire(String json, String champ) {
        Matcher m = Pattern.compile("\"" + champ + "\"\\s*:\\s*\"?([^\",}]+)").matcher(json);
        if (!m.find()) throw new IllegalStateException(champ + " absent de " + json);
        return m.group(1);
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + extraire(body, "token");
    }

    private String collaborateur() throws Exception {
        String email = "collab" + System.nanoTime() + "@beatflow.tn";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nom\":\"C\",\"prenom\":\"Collab\",\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated());
        return login(email, "secret123");
    }

    /** Crée un client + un projet et renvoie l'id du projet */
    private String projet(String admin) throws Exception {
        String client = mvc.perform(post("/api/clients").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"Nour\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String projet = mvc.perform(post("/api/projets").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"libelle\":\"Single Été\",\"budget\":3200,\"client\":{\"id\":" + extraire(client, "id")
                                + "},\"portailToken\":\"tentative-de-fixer-le-lien-soi-meme\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PREPARATION"))
                .andExpect(jsonPath("$.portailToken").doesNotExist())     // impossible d'imposer son propre lien
                .andReturn().getResponse().getContentAsString();
        return extraire(projet, "id");
    }

    @Test
    void parcoursComplet_versionCommentaireApprobation() throws Exception {
        String admin = login("admin@beatflow.tn", "Admin@123");
        String id = projet(admin);

        // L'équipe dépose une version
        String version = mvc.perform(multipart("/api/projets/" + id + "/versions")
                        .file(new MockMultipartFile("fichier", "mix-v1.mp3", "audio/mpeg", FAUX_AUDIO))
                        .param("titre", "Mix V1").header("Authorization", admin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andReturn().getResponse().getContentAsString();
        String vid = extraire(version, "id");

        // L'admin passe le projet en mixage et crée le lien de partage
        mvc.perform(put("/api/projets/" + id + "/statut").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"MIXAGE\"}"))
                .andExpect(status().isOk());
        String token = extraire(mvc.perform(post("/api/projets/" + id + "/portail").header("Authorization", admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "token");

        // L'artiste ouvre le portail SANS compte : il voit son projet, mais pas le budget
        mvc.perform(get("/api/portail/" + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projet").value("Single Été"))
                .andExpect(jsonPath("$.client").value("Nour"))
                .andExpect(jsonPath("$.statut").value("MIXAGE"))
                .andExpect(jsonPath("$.budget").doesNotExist())
                .andExpect(jsonPath("$.versions[0].titre").value("Mix V1"));

        // ... écoute la version
        mvc.perform(get("/api/portail/" + token + "/versions/" + vid + "/audio"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("audio/mpeg"))
                .andExpect(content().bytes(FAUX_AUDIO));

        // ... commente à 01:24
        mvc.perform(post("/api/portail/" + token + "/versions/" + vid + "/commentaires")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"positionSecondes\":84,\"texte\":\"Could we lower the vocal slightly here?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.auteur").value("Nour"))
                .andExpect(jsonPath("$.auteurType").value("CLIENT"));

        // ... et approuve la version
        mvc.perform(post("/api/portail/" + token + "/versions/" + vid + "/decision")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROUVEE\",\"message\":\"Parfait !\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("APPROUVEE"));

        // L'équipe voit le retour, et le compteur de la page d'accueil le signale
        mvc.perform(get("/api/projets/" + id + "/versions").header("Authorization", admin))
                .andExpect(jsonPath("$[0].statut").value("APPROUVEE"))
                .andExpect(jsonPath("$[0].commentaires[0].positionSecondes").value(84.0))
                .andExpect(jsonPath("$[0].commentaires[0].texte").value(containsString("lower the vocal")));
        mvc.perform(get("/api/studio/retours").header("Authorization", admin))
                .andExpect(jsonPath("$.nonTraites").value(greaterThanOrEqualTo(1)));

        // Régénérer le lien : l'ancien ne fonctionne plus
        mvc.perform(post("/api/projets/" + id + "/portail").header("Authorization", admin)).andExpect(status().isOk());
        mvc.perform(get("/api/portail/" + token)).andExpect(status().isNotFound());
    }

    @Test
    void lienInvalide_renvoie404() throws Exception {
        mvc.perform(get("/api/portail/nimportequoi-nimportequoi-123")).andExpect(status().isNotFound());
        mvc.perform(get("/api/portail/court")).andExpect(status().isNotFound());
    }

    @Test
    void droitsDuCollaborateur() throws Exception {
        String admin = login("admin@beatflow.tn", "Admin@123");
        String id = projet(admin);
        String collab = collaborateur();

        // peut déposer une version (= ajouter)...
        mvc.perform(multipart("/api/projets/" + id + "/versions")
                        .file(new MockMultipartFile("fichier", "demo.wav", "audio/wav", FAUX_AUDIO))
                        .param("titre", "Maquette").header("Authorization", collab))
                .andExpect(status().isCreated());
        // ... mais pas créer le lien de partage, changer le statut ni supprimer
        mvc.perform(post("/api/projets/" + id + "/portail").header("Authorization", collab)).andExpect(status().isForbidden());
        mvc.perform(put("/api/projets/" + id + "/statut").header("Authorization", collab)
                .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"LIVRE\"}")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/projets/" + id + "/versions/1").header("Authorization", collab)).andExpect(status().isForbidden());
    }

    @Test
    void fichierNonAudio_refuse() throws Exception {
        String admin = login("admin@beatflow.tn", "Admin@123");
        String id = projet(admin);
        mvc.perform(multipart("/api/projets/" + id + "/versions")
                        .file(new MockMultipartFile("fichier", "virus.exe", "application/octet-stream", FAUX_AUDIO))
                        .param("titre", "Pas un son").header("Authorization", admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Format non supporté")));
    }
}
