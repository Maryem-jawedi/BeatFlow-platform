package tn.ensi.psm;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Page « Utilisateurs » : réservée à l'admin, avec des garde-fous côté serveur */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UtilisateurAdminTest {

    @Autowired
    private MockMvc mvc;

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private String admin() throws Exception {
        return login("admin@beatflow.tn", "Admin@123");
    }

    /** Inscrit un collaborateur et renvoie {email, token} */
    private String[] collaborateur() throws Exception {
        String email = "collab" + System.nanoTime() + "@beatflow.tn";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nom\":\"Test\",\"prenom\":\"Collab\",\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated());
        return new String[]{email, login(email, "secret123")};
    }

    private long idDe(String email, String admin) throws Exception {
        String body = mvc.perform(get("/api/users").header("Authorization", admin))
                .andReturn().getResponse().getContentAsString();
        List<Integer> ids = JsonPath.read(body, "$[?(@.email == '" + email + "')].id");
        return ids.get(0);
    }

    @Test
    void liste_reserveeAdmin_sansMotDePasse() throws Exception {
        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users").header("Authorization", collaborateur()[1])).andExpect(status().isForbidden());

        mvc.perform(get("/api/users").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'admin@beatflow.tn')].roles[0].libelle").value("ADMIN"))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("password"))));
    }

    @Test
    void promotion_effetImmediat() throws Exception {
        String admin = admin();
        String[] c = collaborateur();
        long id = idDe(c[0], admin);

        mvc.perform(put("/api/users/" + id + "/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0].libelle").value("ADMIN"));

        // Le même token (émis quand il était collaborateur) donne maintenant accès : les rôles sont relus en base
        mvc.perform(get("/api/users").header("Authorization", c[1])).andExpect(status().isOk());

        // ... et la rétrogradation retire l'accès aussitôt
        mvc.perform(put("/api/users/" + id + "/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"COLLABORATEUR\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/users").header("Authorization", c[1])).andExpect(status().isForbidden());
    }

    @Test
    void suppression_compteInutilisableEnsuite() throws Exception {
        String admin = admin();
        String[] c = collaborateur();
        long id = idDe(c[0], admin);

        mvc.perform(delete("/api/users/" + id).header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/clients").header("Authorization", c[1]))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.raison").value(containsString("n'existe plus")));
        mvc.perform(delete("/api/users/" + id).header("Authorization", admin)).andExpect(status().isNotFound());
    }

    @Test
    void gardeFous() throws Exception {
        String admin = admin();
        long moi = idDe("admin@beatflow.tn", admin);

        mvc.perform(put("/api/users/" + moi + "/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"COLLABORATEUR\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("propre rôle")));
        mvc.perform(delete("/api/users/" + moi).header("Authorization", admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("propre compte")));

        long autre = idDe(collaborateur()[0], admin);
        mvc.perform(put("/api/users/" + autre + "/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"SUPERADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Rôle inconnu")));
        mvc.perform(put("/api/users/" + autre + "/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/users/999999/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isNotFound());
    }
}
