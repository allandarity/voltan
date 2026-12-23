package voltan.watchlist.domain;

/** The only thing in an export that identifies a film from one upload to the next. */
public record LetterboxdUri(String value) {
    public LetterboxdUri {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A listed film needs a Letterboxd link");
        }
    }
}
