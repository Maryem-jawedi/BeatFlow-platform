package tn.ensi.psm;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sur Railway, le navigateur parle en https au proxy, qui transmet en http à l'application.
 * Sans configuration, Spring croyait que le site appelait l'API "depuis un autre site" et répondait
 * 403 "Invalid CORS request" (affiché « Accès refusé » par Angular) dès la connexion.
 */
@SpringBootTest(properties = "RAILWAY_PUBLIC_DOMAIN=secours.up.railway.app")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProxyRailwayTest {

    private static final String LOGIN = "{\"email\":\"admin@beatflow.tn\",\"password\":\"Admin@123\"}";

    @Autowired
    private MockMvc mvc;

    @Test
    void connexion_derriereLeProxyHttps_fonctionne() throws Exception {
        String domaine = "beatflow-demo.up.railway.app";
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN)
                        .header("Host", domaine)
                        .header("Origin", "https://" + domaine)
                        .header("X-Forwarded-Proto", "https"))
                .andExpect(status().isOk());
    }

    @Test
    void domainePublicRailway_autoriseMemeSansEnTetesDuProxy() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN)
                        .header("Host", "interne:8080")
                        .header("Origin", "https://secours.up.railway.app"))
                .andExpect(status().isOk());
    }

    @Test
    void developpementAngular_toujoursAutorise() throws Exception {
        mvc.perform(options("/api/clients")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void autreSite_toujoursRefuse() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN)
                        .header("Origin", "https://site-pirate.example"))
                .andExpect(status().isForbidden());
    }
}
