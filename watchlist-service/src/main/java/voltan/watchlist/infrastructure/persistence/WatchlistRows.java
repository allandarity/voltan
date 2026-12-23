package voltan.watchlist.infrastructure.persistence;

import org.springframework.data.repository.CrudRepository;

interface WatchlistRows extends CrudRepository<WatchlistRow, String> {
}
