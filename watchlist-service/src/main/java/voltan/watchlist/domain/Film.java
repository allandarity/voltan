package voltan.watchlist.domain;

import org.jspecify.annotations.Nullable;

/**
 * A film as TMDB knows it.
 *
 * @param votes how many people rated it, which tells a well-known film from an obscure namesake
 */
public record Film(TmdbId id, FilmTitle title, @Nullable FilmTitle originalTitle, @Nullable Integer year,
                   @Nullable String posterPath, int votes) {

    boolean isCalled(FilmTitle wanted) {
        return title.isSameAs(wanted) || originalTitle != null && originalTitle.isSameAs(wanted);
    }

    boolean isFrom(int wanted, int tolerance) {
        return year != null && Math.abs(year - wanted) <= tolerance;
    }
}
