package voltan.gateway;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"voltan.client-secret=test", "voltan.services.extra.path=/api/extra/**"})
@AutoConfigureMockMvc
class ServiceRoutesTest {

    /** Answers with the path and token it was sent. */
    private static final HttpServer service = start();

    @Autowired
    MockMvc mvc;
    @Autowired
    ClientRegistrationRepository clients;
    @MockitoBean
    OAuth2AuthorizedClientManager tokens;

    private static HttpServer start() {
        try {
            var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/", exchange -> {
                byte[] answer = (exchange.getRequestURI() + " " + exchange.getRequestHeaders().getFirst("Authorization"))
                        .getBytes();
                exchange.sendResponseHeaders(200, answer.length);
                exchange.getResponseBody().write(answer);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void addresses(DynamicPropertyRegistry registry) {
        for (String name : new String[] {"library", "watchlist", "requests", "extra"}) {
            registry.add("voltan.services." + name + ".url", () -> "http://localhost:" + service.getAddress().getPort());
        }
    }

    @AfterAll
    static void stop() {
        service.stop(0);
    }

    @Test
    void everyConfiguredServiceGetsThePersonsToken() throws Exception {
        var token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "sams-token", Instant.now(),
                Instant.now().plusSeconds(60));
        when(tokens.authorize(any())).thenReturn(new OAuth2AuthorizedClient(
                clients.findByRegistrationId("keycloak"), "sam", token));
        for (String path : new String[] {"/api/library/movies", "/api/watchlist", "/api/requests", "/api/extra/x?y=1"}) {
            mvc.perform(get(path).with(oidcLogin())).andExpect(status().isOk())
                    .andExpect(content().string(path + " Bearer sams-token"));
        }
    }

    @Test
    void anApiThatIsNotConfiguredDoesNotExist() throws Exception {
        mvc.perform(get("/api/other").with(oidcLogin())).andExpect(status().isNotFound());
    }
}
