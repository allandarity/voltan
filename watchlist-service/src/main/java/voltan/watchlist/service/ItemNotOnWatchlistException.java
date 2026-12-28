package voltan.watchlist.service;

import java.util.UUID;

public class ItemNotOnWatchlistException extends RuntimeException {
    ItemNotOnWatchlistException(UUID id) {
        super("Not on this watchlist: " + id);
    }
}
