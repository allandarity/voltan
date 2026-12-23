package voltan.watchlist.domain;

public class ItemNotOnWatchlistException extends RuntimeException {
    public ItemNotOnWatchlistException(ItemId id) {
        super("Not on this watchlist: " + id.value());
    }
}
