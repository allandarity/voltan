package voltan.requests.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Only asks where a boxd.it link points. The address it gives names the film, so the Letterboxd page itself is never
 * opened, which keeps us off their site and safe from being sent anywhere else.
 */
@Component
public class LetterboxdShortLinkClient {

    private static final Logger log = LoggerFactory.getLogger(LetterboxdShortLinkClient.class);
    private static final Duration PATIENCE = Duration.ofSeconds(5);

    private final RestClient client;

    LetterboxdShortLinkClient(@Value("${voltan.letterboxd.short-link-url}") String url) {
        var http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).connectTimeout(PATIENCE).build();
        var requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(PATIENCE);
        this.client = RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }

    /** Empty when the link leads nowhere. */
    public Optional<String> findTarget(String code) {
        try {
            ResponseEntity<Void> answer = client.get().uri("/{code}", code).retrieve().toBodilessEntity();
            return Optional.ofNullable(answer.getHeaders().getLocation()).map(URI::toString);
        } catch (RestClientException e) {
            log.info("Short link {} could not be followed: {}", code, e.getMessage());
            return Optional.empty();
        }
    }
}
