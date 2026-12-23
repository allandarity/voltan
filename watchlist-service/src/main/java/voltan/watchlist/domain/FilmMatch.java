package voltan.watchlist.domain;

import org.jspecify.annotations.Nullable;

/** What we keep about the film an item turned out to be. */
public record FilmMatch(TmdbId tmdbId, @Nullable String posterPath) {

    static FilmMatch of(Film film) {
        return new FilmMatch(film.id(), film.posterPath());
    }
}
