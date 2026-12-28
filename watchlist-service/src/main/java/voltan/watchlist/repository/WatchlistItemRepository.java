package voltan.watchlist.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import voltan.watchlist.entity.WatchlistItem;

public interface WatchlistItemRepository extends ListCrudRepository<WatchlistItem, UUID> {

    List<WatchlistItem> findByOwnerId(String ownerId);

    @Query("SELECT * FROM watchlist_item WHERE owner_id = :ownerId ORDER BY added_on DESC NULLS LAST, title")
    List<WatchlistItem> findNewestFirst(String ownerId);

    Optional<WatchlistItem> findByIdAndOwnerId(UUID id, String ownerId);
}
