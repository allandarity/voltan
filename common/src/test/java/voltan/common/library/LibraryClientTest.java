package voltan.common.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class LibraryClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final LibraryClient library =
            new LibraryClientConfig().libraryClient(builder, new LibraryClientProperties("http://library.test"));

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void asksAsTheSignedInPerson() {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                Jwt.withTokenValue("sams-token").header("alg", "none").subject("sam").build()));
        server.expect(requestTo("http://library.test/api/library/availability")).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer sams-token"))
                .andExpect(content().json("{\"tmdbIds\": [949]}"))
                .andRespond(withSuccess("{\"availableTmdbIds\": [949]}", MediaType.APPLICATION_JSON));
        assertThat(library.availableAmong(Set.of(949))).containsExactly(949);
        server.verify();
    }

    @Test
    void doesNotAskAboutNothing() {
        server.expect(ExpectedCount.never(), anything());
        assertThat(library.availableAmong(Set.of())).isEmpty();
        server.verify();
    }

    @Test
    void anOutageIsNotAnEmptyLibrary() {
        server.expect(anything()).andRespond(withServerError());
        server.expect(anything()).andRespond(withException(new IOException("refused")));
        assertThatThrownBy(() -> library.availableAmong(Set.of(1))).isInstanceOf(LibraryUnavailableException.class);
        assertThatThrownBy(() -> library.availableAmong(Set.of(1))).isInstanceOf(LibraryUnavailableException.class);
    }
}
