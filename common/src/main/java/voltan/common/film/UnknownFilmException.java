package voltan.common.film;

public class UnknownFilmException extends RuntimeException {
    public UnknownFilmException(int tmdbId) {
        super("TMDB has no film " + tmdbId);
    }
}
