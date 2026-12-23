package voltan.requests.application;

import voltan.requests.domain.TmdbId;

public class UnknownFilmException extends RuntimeException {
    public UnknownFilmException(TmdbId id) {
        super("TMDB has no film " + id.value());
    }
}
