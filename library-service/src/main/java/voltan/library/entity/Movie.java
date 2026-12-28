package voltan.library.entity;

import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

/**
 * A film we have. Never updated: every sync replaces them all, which is why it always counts as new.
 *
 * @param id     the media server's own identifier
 * @param tmdbId null when the media server has not identified the film, so nothing can be matched to it
 */
@Table("movie")
public record Movie(@Id @Column("jellyfin_id") String id, String title, @Nullable Integer year,
                    @Nullable Integer tmdbId, @Nullable String imdbId) implements Persistable<String> {

    @Override
    public String getId() {
        return id;
    }

    @Override
    @Transient
    public boolean isNew() {
        return true;
    }
}
