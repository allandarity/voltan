package voltan.watchlist.domain;

/** Identifies a film across services, whatever its title or language. */
public record TmdbId(int value) {
    public TmdbId {
        if (value <= 0) {
            throw new IllegalArgumentException("Not a TMDB ID: " + value);
        }
    }
}
