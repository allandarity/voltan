package voltan.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "voltan.client-secret=test")
@AutoConfigureMockMvc
class EndedLoginTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    OAuth2AuthorizedClientManager tokens;

    private MockHttpSession callWhenRefreshFailsWith(String error, int expectedStatus) throws Exception {
        when(tokens.authorize(any())).thenThrow(new ClientAuthorizationException(new OAuth2Error(error), "keycloak"));
        var session = new MockHttpSession();
        mvc.perform(get("/api/watchlist").session(session).with(oidcLogin())).andExpect(status().is(expectedStatus));
        return session;
    }

    @Test
    void aLoginEndedByKeycloakSignsThePersonOut() throws Exception {
        assertThat(callWhenRefreshFailsWith("invalid_grant", 401).isInvalid()).isTrue();
    }

    @Test
    void aKeycloakOutageDoesNot() throws Exception {
        assertThat(callWhenRefreshFailsWith("invalid_token_response", 503).isInvalid()).isFalse();
    }
}
