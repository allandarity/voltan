package voltan.library.api;

import org.jspecify.annotations.Nullable;
import voltan.library.domain.Movie;

record MovieResponse(String jellyfinId, String title, @Nullable Integer year, @Nullable Integer tmdbId,
                     @Nullable String imdbId) {

    static MovieResponse from(Movie movie) {
        return new MovieResponse(movie.id().value(), movie.title(), movie.year(),
                movie.tmdbId() == null ? null : movie.tmdbId().value(), movie.imdbId());
    }
}
