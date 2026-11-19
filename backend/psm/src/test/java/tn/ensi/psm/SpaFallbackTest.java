package tn.ensi.psm;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Le jar embarque Angular : les routes Angular doivent renvoyer index.html sans authentification,
 * tandis que l'API reste protégée.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SpaFallbackTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void routesAngular_renvoientIndexHtml_sansToken() throws Exception {
        for (String route : new String[]{"/accueil", "/clients", "/auth/login", "/une/page/inexistante"}) {
            mvc.perform(get(route))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("BeatFlow test index")));
        }
    }

    @Test
    void fichiersStatiques_serviesTelsQuels() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("app-root")));
    }

    @Test
    void api_resteProtegee() throws Exception {
        mvc.perform(get("/api/clients")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/nexiste-pas")).andExpect(status().isUnauthorized());
    }
}
