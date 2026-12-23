package voltan.requests.infrastructure.persistence;

import java.time.Instant;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;
import voltan.requests.domain.Decision;

/** The table layout, kept apart from the domain so either can change without the other. */
@Table("film_request")
record FilmRequestRow(@Id Integer tmdbId, @Version int version, String title, @Nullable Integer year,
                      @Nullable String posterPath, Decision status,
                      @MappedCollection(idColumn = "tmdb_id") Set<SupporterRow> supporters) {

    @Table("film_request_supporter")
    record SupporterRow(String userId, String name, Instant requestedAt) {
    }
}
