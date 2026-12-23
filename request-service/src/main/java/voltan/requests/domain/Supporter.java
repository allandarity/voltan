package voltan.requests.domain;

import java.time.Instant;

/** Someone behind a request, and since when. */
public record Supporter(Person person, Instant since) {
}
