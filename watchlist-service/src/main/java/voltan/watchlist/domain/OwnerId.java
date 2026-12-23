package voltan.watchlist.domain;

/** The person a watchlist belongs to. */
public record OwnerId(String value) {
    public OwnerId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A watchlist needs an owner");
        }
    }
}
