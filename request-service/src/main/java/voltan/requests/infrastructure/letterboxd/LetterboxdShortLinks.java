package voltan.requests.infrastructure.letterboxd;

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
import voltan.requests.domain.FilmReference;
import voltan.requests.domain.FilmReference.Page;
import voltan.requests.domain.ShortLinks;
import voltan.requests.domain.UnrecognisedLinkException;

/**
 * Only asks where a short link points. The address it gives names the film, so the Letterboxd page itself is never
 * opened, which keeps us off their site and safe from being sent anywhere else.
 */
@Component
class LetterboxdShortLinks implements ShortLinks {

    private static final Logger log = LoggerFactory.getLogger(LetterboxdShortLinks.class);
    private static final Duration PATIENCE = Duration.ofSeconds(5);

    private final RestClient client;

    LetterboxdShortLinks(@Value("${voltan.letterboxd.short-link-url}") String url) {
        var http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).connectTimeout(PATIENCE).build();
        var requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(PATIENCE);
        this.client = RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }

    @Override
    public Optional<Page> follow(FilmReference.ShortLink link) {
        try {
            ResponseEntity<Void> answer = client.get().uri("/{code}", link.code()).retrieve().toBodilessEntity();
            return Optional.ofNullable(answer.getHeaders().getLocation()).map(URI::toString)
                    .map(FilmReference::parse)
                    .filter(Page.class::isInstance).map(Page.class::cast);
        } catch (UnrecognisedLinkException e) {
            return Optional.empty();
        } catch (RestClientException e) {
            log.info("Short link {} could not be followed: {}", link.code(), e.getMessage());
            return Optional.empty();
        }
    }
}
