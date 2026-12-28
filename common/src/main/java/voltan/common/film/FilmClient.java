package voltan.common.film;

import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** Knows every film, whether we have it or not. Throws {@link FilmClientException} when it does not answer. */
public interface FilmClient {

    /** @param year narrows the search when given */
    List<Film> search(String title, @Nullable Integer year);

    Optional<Film> find(int tmdbId);

    /** @throws UnknownFilmException when there is no such film */
    default Film get(int tmdbId) {
        return find(tmdbId).orElseThrow(() -> new UnknownFilmException(tmdbId));
    }
}
