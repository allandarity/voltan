package voltan.watchlist.parser;

/** The message is shown to the person who uploaded the file. */
public class UnreadableWatchlistException extends RuntimeException {
    public UnreadableWatchlistException(String message) {
        super(message);
    }
}
