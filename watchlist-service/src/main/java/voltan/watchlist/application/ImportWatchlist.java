package voltan.watchlist.application;

import java.util.List;
import org.springframework.stereotype.Service;
import voltan.watchlist.domain.ListedFilm;
import voltan.watchlist.domain.OwnerId;
import voltan.watchlist.domain.Watchlist;
import voltan.watchlist.domain.WatchlistRepository;

@Service
public class ImportWatchlist {

    /** @param lookupsFailed films left unmatched because TMDB could not be reached; uploading again retries them */
    public record Result(int films, int added, int removed, int unmatched, int lookupsFailed) {
    }

    private final WatchlistFileReader reader;
    private final WatchlistRepository watchlists;
    private final FilmIdentification identification;

    public ImportWatchlist(WatchlistFileReader reader, WatchlistRepository watchlists,
                           FilmIdentification identification) {
        this.reader = reader;
        this.watchlists = watchlists;
        this.identification = identification;
    }

    public Result importFile(OwnerId owner, byte[] file) {
        List<ListedFilm> export = reader.read(file);
        var identified = identification.identify(watchlists.of(owner).unmatchedAmong(export));

        // Looking films up can take a while, so work on a fresh copy in case the owner changed something meanwhile
        Watchlist watchlist = watchlists.of(owner);
        Watchlist.Changes changes = watchlist.replaceWith(export);
        watchlist.identify(identified.films());
        watchlists.save(watchlist);
        return new Result(watchlist.size(), changes.added(), changes.removed(), watchlist.unmatchedCount(),
                identified.failures());
    }
}
