package voltan.watchlist.application;

import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import voltan.watchlist.domain.Availability;
import voltan.watchlist.domain.Library;
import voltan.watchlist.domain.LibraryUnavailableException;
import voltan.watchlist.domain.OwnerId;
import voltan.watchlist.domain.TmdbId;
import voltan.watchlist.domain.WatchlistItem;
import voltan.watchlist.domain.WatchlistRepository;

@Service
public class ViewWatchlist {

    private static final Logger log = LoggerFactory.getLogger(ViewWatchlist.class);

    public record Entry(WatchlistItem item, Availability availability) {
    }

    private final WatchlistRepository watchlists;
    private final Library library;

    public ViewWatchlist(WatchlistRepository watchlists, Library library) {
        this.watchlists = watchlists;
        this.library = library;
    }

    public List<Entry> view(OwnerId owner) {
        var watchlist = watchlists.of(owner);
        Set<TmdbId> held = heldAmong(watchlist.identifiedFilms());
        return watchlist.newestFirst().stream().map(item -> new Entry(item, Availability.of(item, held))).toList();
    }

    /** Null when the library cannot say. The watchlist is still worth showing without it. */
    private Set<TmdbId> heldAmong(Set<TmdbId> films) {
        try {
            return library.heldAmong(films);
        } catch (LibraryUnavailableException e) {
            log.warn(e.getMessage());
            return null;
        }
    }
}
