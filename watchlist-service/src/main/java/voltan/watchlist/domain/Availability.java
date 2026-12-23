package voltan.watchlist.domain;

import java.util.Set;
import org.jspecify.annotations.Nullable;

public enum Availability {
    AVAILABLE,
    MISSING,
    /** We do not know which film it is yet. */
    UNMATCHED,
    /** The library could not be asked, which is not the same as the film being missing. */
    UNKNOWN;

    /** @param held the films the library has, or null when it could not say */
    public static Availability of(WatchlistItem item, @Nullable Set<TmdbId> held) {
        return item.tmdbId()
                .map(film -> held == null ? UNKNOWN : held.contains(film) ? AVAILABLE : MISSING)
                .orElse(UNMATCHED);
    }
}
