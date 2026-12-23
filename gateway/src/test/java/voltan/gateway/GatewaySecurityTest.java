package voltan.gateway;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"voltan.client-secret=test", "voltan.public-url=http://films.test"})
@AutoConfigureMockMvc
class GatewaySecurityTest {

    @Autowired
    MockMvc mvc;

    @Test
    void apiCallsWithoutASessionGet401() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/watchlist")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/requests")).andExpect(status().isUnauthorized());
    }

    @Test
    void openingTheAppWithoutASessionStartsLogin() throws Exception {
        mvc.perform(get("/").accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/oauth2/authorization/keycloak")));
    }

    @Test
    void loginUsesThePublicAddressAndPkce() throws Exception {
        mvc.perform(get("/oauth2/authorization/keycloak"))
                .andExpect(header().string("Location", startsWith("http://films.test/auth/realms/voltan/")))
                .andExpect(header().string("Location", containsString("code_challenge_method=S256")));
    }

    @Test
    void meReportsTheUserAndWhetherTheyAreAnAdmin() throws Exception {
        mvc.perform(get("/api/me").with(oidcLogin().idToken(token -> token
                        .claim("preferred_username", "sam").claim("roles", List.of("admin")))))
                .andExpect(jsonPath("$.username").value("sam"))
                .andExpect(jsonPath("$.admin").value(true));
    }

    @Test
    void changesNeedACsrfToken() throws Exception {
        mvc.perform(post("/logout").with(oidcLogin())).andExpect(status().isForbidden());
        mvc.perform(post("/logout").with(oidcLogin()).with(csrf())).andExpect(status().isOk());
    }

    @Test
    void aFailedLoginStopsInsteadOfLooping() throws Exception {
        mvc.perform(get("/login/oauth2/code/keycloak").param("code", "x").param("state", "stale"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Try again")));
    }

    @Test
    void theKeycloakAdminConsoleIsNotExposed() throws Exception {
        mvc.perform(get("/auth/admin/")).andExpect(status().isNotFound());
    }
}
