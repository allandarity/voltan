package voltan.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "voltan.client-secret=test")
class KeycloakRouteTest {

    private static final AtomicReference<String> hostSeen = new AtomicReference<>();
    private static final AtomicReference<String> upgradeSeen = new AtomicReference<>();
    private static final HttpServer keycloak = startKeycloak();

    @LocalServerPort
    int port;

    private static HttpServer startKeycloak() {
        try {
            var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/auth/realms/voltan/", exchange -> {
                hostSeen.set(exchange.getRequestHeaders().getFirst("Host"));
                upgradeSeen.set(exchange.getRequestHeaders().getFirst("Upgrade"));
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
            });
            server.createContext("/auth/realms/voltan/broken", HttpExchange::close);
            server.createContext("/", exchange -> {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
            });
            server.start();
            return server;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void keycloakAddress(DynamicPropertyRegistry registry) {
        registry.add("voltan.keycloak-url", () -> "http://localhost:" + keycloak.getAddress().getPort() + "/auth");
        registry.add("voltan.web-url", () -> "http://localhost:" + keycloak.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        keycloak.stop(0);
    }

    /** A raw socket, because Java's HTTP clients do not allow the Host header to be set. */
    private String get(String path) throws Exception {
        try (var socket = new Socket(InetAddress.getLoopbackAddress(), port)) {
            socket.getOutputStream().write("""
                    GET %s HTTP/1.1\r
                    Host: 192.168.1.50:8080\r
                    Connection: close\r
                    \r
                    """.formatted(path).getBytes(StandardCharsets.US_ASCII));
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void failuresAreNotAnsweredWithTheWebApp() throws Exception {
        assertThat(get("/auth/realms/voltan/broken")).startsWith("HTTP/1.1 5");
    }

    @Test
    void keycloakSeesTheAddressTheBrowserUsed() throws Exception {
        assertThat(get("/auth/realms/voltan/x")).startsWith("HTTP/1.1 204");
        assertThat(hostSeen.get()).isEqualTo("192.168.1.50:8080");
        assertThat(upgradeSeen.get()).as("HTTP/2 upgrade offered").isNull();
    }
}
