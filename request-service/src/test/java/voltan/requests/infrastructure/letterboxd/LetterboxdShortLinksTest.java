package voltan.requests.infrastructure.letterboxd;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import voltan.requests.domain.FilmReference.Page;
import voltan.requests.domain.FilmReference.ShortLink;

class LetterboxdShortLinksTest {

    private final AtomicInteger calls = new AtomicInteger();
    private HttpServer server;
    private LetterboxdShortLinks links;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        String self = "http://localhost:" + server.getAddress().getPort();
        var targets = Map.of(
                "/film", "https://letterboxd.com/film/lady-bird/",
                "/list", "https://letterboxd.com/sam/list/best/",
                "/inside", self + "/secret");
        server.createContext("/", exchange -> {
            calls.incrementAndGet();
            String target = targets.get(exchange.getRequestURI().getPath());
            if (target != null) {
                exchange.getResponseHeaders().add("Location", target);
            }
            exchange.sendResponseHeaders(target == null ? 404 : 302, -1);
            exchange.close();
        });
        server.start();
        links = new LetterboxdShortLinks(self);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void readsTheFilmFromWhereTheLinkPoints() {
        assertThat(links.follow(new ShortLink("film"))).contains(new Page("lady-bird"));
    }

    @Test
    void otherLinksLeadNowhere() {
        assertThat(links.follow(new ShortLink("list"))).isEmpty();
        assertThat(links.follow(new ShortLink("missing"))).isEmpty();
    }

    @Test
    void neverGoesWhereTheLinkPoints() {
        assertThat(links.follow(new ShortLink("inside"))).isEmpty();
        assertThat(calls).hasValue(1);
    }
}
