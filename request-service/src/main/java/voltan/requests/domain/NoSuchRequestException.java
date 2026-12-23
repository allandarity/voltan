package voltan.requests.domain;

public class NoSuchRequestException extends RuntimeException {
    public NoSuchRequestException(TmdbId film) {
        super("Nobody has requested film " + film.value());
    }
}
