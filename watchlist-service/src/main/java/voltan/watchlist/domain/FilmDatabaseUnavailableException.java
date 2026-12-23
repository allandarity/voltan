package voltan.watchlist.domain;

public class FilmDatabaseUnavailableException extends RuntimeException {
    public FilmDatabaseUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
