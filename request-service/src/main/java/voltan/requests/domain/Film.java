package voltan.requests.domain;

import org.jspecify.annotations.Nullable;

/** A film as TMDB knows it. */
public record Film(TmdbId id, String title, @Nullable Integer year, @Nullable String posterPath) {
}
