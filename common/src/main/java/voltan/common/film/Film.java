package voltan.common.film;

import org.jspecify.annotations.Nullable;

/**
 * A film as TMDB knows it.
 *
 * @param votes how many people rated it, which tells a well-known film from an obscure namesake
 */
public record Film(int tmdbId, String title, @Nullable String originalTitle, @Nullable Integer year,
                   @Nullable String posterPath, int votes) {
}
