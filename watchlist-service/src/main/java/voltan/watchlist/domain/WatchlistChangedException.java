package voltan.watchlist.domain;

public class WatchlistChangedException extends RuntimeException {
    public WatchlistChangedException(Throwable cause) {
        super("The watchlist was changed at the same time", cause);
    }
}
