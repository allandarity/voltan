package voltan.watchlist.domain;

import java.util.UUID;

public record ItemId(UUID value) {

    static ItemId next() {
        return new ItemId(UUID.randomUUID());
    }
}
