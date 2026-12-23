package voltan.library.domain;

import org.jspecify.annotations.Nullable;

/** A film we hold. Without a TMDB ID the media server has not identified it, so nothing can be matched to it. */
public record Movie(MovieId id, String title, @Nullable Integer year, @Nullable TmdbId tmdbId, @Nullable String imdbId) {
}
