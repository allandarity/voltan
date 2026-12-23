package voltan.watchlist.domain;

import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** Knows every film, whether we hold it or not. Throws {@link FilmDatabaseUnavailableException} when unreachable. */
public interface FilmDatabase {

    /** @param year narrows the search when given */
    List<Film> search(String title, @Nullable Integer year);

    Optional<Film> find(TmdbId id);
}
