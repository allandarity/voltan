package voltan.watchlist.service;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import voltan.common.data.ConcurrentChangeException;
import voltan.common.film.Film;
import voltan.common.film.FilmClient;
import voltan.common.library.LibraryClient;
import voltan.common.library.LibraryUnavailableException;
import voltan.watchlist.dto.Availability;
import voltan.watchlist.dto.FilmResponse;
import voltan.watchlist.dto.WatchlistEntryResponse;
import voltan.watchlist.entity.Watchlist;
import voltan.watchlist.entity.WatchlistItem;
import voltan.watchlist.repository.WatchlistItemRepository;
import voltan.watchlist.repository.WatchlistRepository;

@Service
public class WatchlistService {

    private static final Logger log = LoggerFactory.getLogger(WatchlistService.class);

    private final WatchlistRepository watchlists;
    private final WatchlistItemRepository items;
    private final LibraryClient library;
    private final FilmClient films;
    private final TransactionTemplate transaction;

    WatchlistService(WatchlistRepository watchlists, WatchlistItemRepository items, LibraryClient library,
                     FilmClient films, TransactionTemplate transaction) {
        this.watchlists = watchlists;
        this.items = items;
        this.library = library;
        this.films = films;
        this.transaction = transaction;
    }

    public List<WatchlistEntryResponse> getWatchlist(String ownerId) {
        List<WatchlistItem> watchlist = items.findNewestFirst(ownerId);
        Set<Integer> held = heldAmong(watchlist);
        return watchlist.stream()
                .map(item -> new WatchlistEntryResponse(
                        WatchlistMapper.toWatchlistFilm(item), availabilityOf(item, held)))
                .toList();
    }

    /** Null when the library cannot say. The watchlist is still worth showing without it. */
    private @Nullable Set<Integer> heldAmong(List<WatchlistItem> watchlist) {
        try {
            return library.availableAmong(watchlist.stream().map(WatchlistItem::tmdbId).filter(Objects::nonNull)
                    .collect(Collectors.toSet()));
        } catch (LibraryUnavailableException e) {
            log.warn(e.getMessage());
            return null;
        }
    }

    private static Availability availabilityOf(WatchlistItem item, @Nullable Set<Integer> held) {
        if (!item.isMatched()) {
            return Availability.UNMATCHED;
        }
        if (held == null) {
            return Availability.UNKNOWN;
        }
        return held.contains(item.tmdbId()) ? Availability.AVAILABLE : Availability.MISSING;
    }

    /** Candidates for a film we could not identify. */
    public List<FilmResponse> searchFilms(String title) {
        return films.search(title, null).stream().map(WatchlistMapper::toResponse).toList();
    }

    /** The owner's own choice, which also replaces an earlier match. */
    public void matchFilm(String ownerId, UUID itemId, int tmdbId) {
        Film film = films.get(tmdbId);
        ConcurrentChangeException.detect(() -> transaction.executeWithoutResult(status -> {
            Watchlist watchlist = watchlists.findById(ownerId)
                    .orElseThrow(() -> new ItemNotOnWatchlistException(itemId));
            watchlists.save(watchlist);
            WatchlistItem item = items.findByIdAndOwnerId(itemId, ownerId)
                    .orElseThrow(() -> new ItemNotOnWatchlistException(itemId));
            items.save(item.matchedTo(film));
        }));
    }
}
