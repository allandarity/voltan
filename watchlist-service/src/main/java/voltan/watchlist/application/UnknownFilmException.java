package voltan.watchlist.application;

import voltan.watchlist.domain.TmdbId;

public class UnknownFilmException extends RuntimeException {
    public UnknownFilmException(TmdbId id) {
        super("TMDB has no film " + id.value());
    }
}
