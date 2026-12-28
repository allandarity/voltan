package voltan.requests.entity;

import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

/**
 * A film people would like added. There is one per film: whoever asks later joins the first.
 *
 * @param version reveals when someone else saved the request in the meantime
 */
@Table("film_request")
public record FilmRequest(@Id Integer tmdbId, @Version int version, String title, @Nullable Integer year,
                          @Nullable String posterPath, @Column("status") Decision decision,
                          @MappedCollection(idColumn = "tmdb_id") Set<Supporter> supporters) {

    public FilmRequest withDecision(Decision decision) {
        return new FilmRequest(tmdbId, version, title, year, posterPath, decision, supporters);
    }

    public FilmRequest withSupporters(Set<Supporter> supporters) {
        return new FilmRequest(tmdbId, version, title, year, posterPath, decision, supporters);
    }

    public boolean isSupportedBy(String userId) {
        return supporters.stream().anyMatch(supporter -> supporter.userId().equals(userId));
    }
}
