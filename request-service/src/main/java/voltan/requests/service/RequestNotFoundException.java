package voltan.requests.service;

public class RequestNotFoundException extends RuntimeException {
    RequestNotFoundException(int tmdbId) {
        super("Nobody has requested film " + tmdbId);
    }
}
