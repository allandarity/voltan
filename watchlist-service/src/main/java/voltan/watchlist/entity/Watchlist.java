package voltan.watchlist.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/**
 * Someone's list as a whole. Every change to its items also saves this, so its version reveals two changes at the same
 * time.
 */
@Table("watchlist")
public record Watchlist(@Id String ownerId, @Version int version) {

    public static Watchlist startedBy(String ownerId) {
        return new Watchlist(ownerId, 0);
    }
}
