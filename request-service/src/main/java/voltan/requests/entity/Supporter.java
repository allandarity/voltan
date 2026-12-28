package voltan.requests.entity;

import java.time.Instant;
import org.springframework.data.relational.core.mapping.Table;

/** Someone who asked for a film. The name is how they were called when they asked. */
@Table("film_request_supporter")
public record Supporter(String userId, String name, Instant requestedAt) {
}
