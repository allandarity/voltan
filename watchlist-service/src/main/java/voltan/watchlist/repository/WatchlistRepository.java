package voltan.watchlist.repository;

import org.springframework.data.repository.CrudRepository;
import voltan.watchlist.entity.Watchlist;

public interface WatchlistRepository extends CrudRepository<Watchlist, String> {
}
