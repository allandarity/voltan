package voltan.watchlist.entity;

import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;
import voltan.common.film.Film;
import voltan.watchlist.parser.ListedFilm;

/**
 * A film on someone's watchlist.
 *
 * @param id            null until it is first saved
 * @param letterboxdUri the only thing in an export that identifies a film from one upload to the next
 * @param tmdbId        null until we know which film it is, found automatically or chosen by hand
 */
@Table("watchlist_item")
public record WatchlistItem(@Id @Nullable UUID id, String ownerId, String letterboxdUri, String title,
                            @Nullable Integer year, @Nullable LocalDate addedOn, @Nullable Integer tmdbId,
                            @Nullable String posterPath) {

    public static WatchlistItem of(String ownerId, ListedFilm film) {
        return new WatchlistItem(null, ownerId, film.letterboxdUri(), film.title(), film.year(), film.addedOn(), null, null);
    }

    public WatchlistItem withId(UUID id) {
        return new WatchlistItem(id, ownerId, letterboxdUri, title, year, addedOn, tmdbId, posterPath);
    }

    /** Takes over changed details from a newer export, but stays the same item with the same match. */
    public WatchlistItem relistedAs(ListedFilm film) {
        return new WatchlistItem(id, ownerId, letterboxdUri, film.title(), film.year(), film.addedOn(), tmdbId, posterPath);
    }

    public WatchlistItem matchedTo(Film film) {
        return new WatchlistItem(id, ownerId, letterboxdUri, title, year, addedOn, film.tmdbId(), film.posterPath());
    }

    public boolean isMatched() {
        return tmdbId != null;
    }
}
