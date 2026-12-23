package voltan.watchlist.infrastructure.persistence;

import java.util.stream.Collectors;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import voltan.watchlist.domain.FilmMatch;
import voltan.watchlist.domain.FilmTitle;
import voltan.watchlist.domain.ItemId;
import voltan.watchlist.domain.LetterboxdUri;
import voltan.watchlist.domain.ListedFilm;
import voltan.watchlist.domain.OwnerId;
import voltan.watchlist.domain.TmdbId;
import voltan.watchlist.domain.Watchlist;
import voltan.watchlist.domain.WatchlistChangedException;
import voltan.watchlist.domain.WatchlistItem;
import voltan.watchlist.domain.WatchlistRepository;

@Repository
class JdbcWatchlistRepository implements WatchlistRepository {

    private final WatchlistRows rows;

    JdbcWatchlistRepository(WatchlistRows rows) {
        this.rows = rows;
    }

    @Override
    public Watchlist of(OwnerId owner) {
        return rows.findById(owner.value())
                .map(row -> Watchlist.restore(owner, row.version(),
                        row.items().stream().map(JdbcWatchlistRepository::toDomain).toList()))
                .orElseGet(() -> Watchlist.emptyFor(owner));
    }

    @Override
    public void save(Watchlist watchlist) {
        var items = watchlist.newestFirst().stream().map(JdbcWatchlistRepository::toRow).collect(Collectors.toSet());
        try {
            rows.save(new WatchlistRow(watchlist.owner().value(), watchlist.version(), items));
        } catch (OptimisticLockingFailureException e) {
            throw new WatchlistChangedException(e);
        }
    }

    private static WatchlistItem toDomain(WatchlistRow.Item row) {
        var listed = new ListedFilm(new LetterboxdUri(row.letterboxdUri()), new FilmTitle(row.title()), row.year(),
                row.addedOn());
        var match = row.tmdbId() == null ? null : new FilmMatch(new TmdbId(row.tmdbId()), row.posterPath());
        return new WatchlistItem(new ItemId(row.id()), listed, match);
    }

    private static WatchlistRow.Item toRow(WatchlistItem item) {
        ListedFilm listed = item.listed();
        FilmMatch match = item.match();
        return new WatchlistRow.Item(item.id().value(), listed.uri().value(), listed.title().value(), listed.year(),
                listed.addedOn(), match == null ? null : match.tmdbId().value(),
                match == null ? null : match.posterPath());
    }
}
