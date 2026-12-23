package voltan.watchlist.infrastructure.persistence;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

/** The table layout, kept apart from the domain so either can change without the other. */
@Table("watchlist")
record WatchlistRow(@Id String ownerId, @Version int version, @MappedCollection(idColumn = "owner_id") Set<Item> items) {

    @Table("watchlist_item")
    record Item(UUID id, String letterboxdUri, String title, @Nullable Integer year, @Nullable LocalDate addedOn,
                @Nullable Integer tmdbId, @Nullable String posterPath) {
    }
}
