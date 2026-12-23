package voltan.requests.api;

import org.jspecify.annotations.Nullable;
import voltan.requests.domain.Film;

record FilmResponse(int tmdbId, String title, @Nullable Integer year, @Nullable String posterPath) {

    static FilmResponse from(Film film) {
        return new FilmResponse(film.id().value(), film.title(), film.year(), film.posterPath());
    }
}
