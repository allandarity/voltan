package voltan.watchlist.domain;

import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** Has no match until its film is identified, automatically or by hand. */
public record WatchlistItem(ItemId id, ListedFilm listed, @Nullable FilmMatch match) {

    static WatchlistItem add(ListedFilm listed) {
        return new WatchlistItem(ItemId.next(), listed, null);
    }

    /** Takes over changed details from a newer export, but stays the same item with the same match. */
    WatchlistItem relistedAs(ListedFilm newer) {
        return new WatchlistItem(id, newer, match);
    }

    WatchlistItem matchedTo(Film film) {
        return new WatchlistItem(id, listed, FilmMatch.of(film));
    }

    public boolean isMatched() {
        return match != null;
    }

    public Optional<TmdbId> tmdbId() {
        return Optional.ofNullable(match).map(FilmMatch::tmdbId);
    }
}
