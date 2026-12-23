package voltan.watchlist.api;

import org.jspecify.annotations.Nullable;
import voltan.watchlist.domain.Film;

record FilmResponse(int tmdbId, String title, @Nullable String originalTitle, @Nullable Integer year,
                    @Nullable String posterPath) {

    static FilmResponse from(Film film) {
        return new FilmResponse(film.id().value(), film.title().value(),
                film.originalTitle() == null ? null : film.originalTitle().value(), film.year(), film.posterPath());
    }
}
