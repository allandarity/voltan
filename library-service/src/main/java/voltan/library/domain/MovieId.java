package voltan.library.domain;

/** The media server's own identifier for a film. */
public record MovieId(String value) {
    public MovieId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A movie needs an ID");
        }
    }
}
