package voltan.requests.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LetterboxdShortLinkClientTest {

    private final AtomicInteger calls = new AtomicInteger();
    private HttpServer server;
    private LetterboxdShortLinkClient links;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        String self = "http://localhost:" + server.getAddress().getPort();
        var targets = Map.of(
                "/film", "https://letterboxd.com/film/lady-bird/",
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
        links = new LetterboxdShortLinkClient(self);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void saysWhereALinkPoints() {
        assertThat(links.findTarget("film")).contains("https://letterboxd.com/film/lady-bird/");
        assertThat(links.findTarget("missing")).isEmpty();
    }

    @Test
    void neverGoesWhereTheLinkPoints() {
        links.findTarget("inside");
        assertThat(calls).hasValue(1);
    }
}
