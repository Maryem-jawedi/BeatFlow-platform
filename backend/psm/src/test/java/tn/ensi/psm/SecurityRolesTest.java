package tn.ensi.psm;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Vérifie la distinction 401 / 403 :
 *  - 401 : pas de token ou token invalide
 *  - 403 : COLLABORATEUR authentifié qui tente une action réservée à l'ADMIN
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityRolesTest {

    @Autowired
    private MockMvc mvc;

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"token\"\s*:\s*\"([^\"]+)\"").matcher(body);
        if (!m.find()) throw new IllegalStateException("Pas de token dans : " + body);
        return "Bearer " + m.group(1);
    }

    private String collaborateurToken() throws Exception {
        String email = "collab" + System.nanoTime() + "@beatflow.tn";
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Test\",\"prenom\":\"Collab\",\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated());
        return login(email, "secret123");
    }

    @Test
    void sansToken_renvoie401() throws Exception {
        mvc.perform(get("/api/clients")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/clients/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void mauvaisMotDePasse_renvoie401() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@beatflow.tn\",\"password\":\"faux\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void collaborateur_peutLireEtCreer() throws Exception {
        String token = collaborateurToken();
        mvc.perform(get("/api/clients").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(post("/api/clients").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Studio X\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void collaborateur_modifierOuSupprimer_renvoie403() throws Exception {
        String token = collaborateurToken();
        mvc.perform(put("/api/clients/1").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Modifié\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(delete("/api/clients/1").header("Authorization", token))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/projets/1").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_peutSupprimer() throws Exception {
        String token = login("admin@beatflow.tn", "Admin@123");
        // client inexistant -> 404 (et non 401/403) : l'admin a bien le droit
        mvc.perform(delete("/api/clients/999999").header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void erreursDeToken_raisonExpliquee() throws Exception {
        String bearer = collaborateurToken();          // "Bearer eyJ..."
        String token = bearer.substring(7);

        mvc.perform(put("/api/projets/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.raison").value(org.hamcrest.Matchers.containsString("absent")));
        mvc.perform(put("/api/projets/1").header("Authorization", "Bearer " + bearer))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.raison").value(org.hamcrest.Matchers.containsString("en double")));
        mvc.perform(put("/api/projets/1").header("Authorization", "Bearer \"" + token + "\""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.raison").value(org.hamcrest.Matchers.containsString("guillemets")));
        mvc.perform(put("/api/projets/1").header("Authorization", token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.raison").value(org.hamcrest.Matchers.containsString("commencer par")));
        mvc.perform(put("/api/projets/1").header("Authorization", "Bearer " + token.substring(0, token.length() - 3) + "abc"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.raison").value(org.hamcrest.Matchers.containsString("Signature invalide")));
        // et avec le bon header : 403 avec l'identité dans la raison
        mvc.perform(put("/api/projets/1").header("Authorization", bearer))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.raison").value(org.hamcrest.Matchers.containsString("ROLE_COLLABORATEUR")));
    }
}
