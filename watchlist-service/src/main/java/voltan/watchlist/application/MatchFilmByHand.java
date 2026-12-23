package voltan.watchlist.application;

import java.util.List;
import org.springframework.stereotype.Service;
import voltan.watchlist.domain.Film;
import voltan.watchlist.domain.FilmDatabase;
import voltan.watchlist.domain.ItemId;
import voltan.watchlist.domain.OwnerId;
import voltan.watchlist.domain.TmdbId;
import voltan.watchlist.domain.WatchlistRepository;

/** For films we could not identify: search for candidates, then choose one. */
@Service
public class MatchFilmByHand {

    private final WatchlistRepository watchlists;
    private final FilmDatabase films;

    public MatchFilmByHand(WatchlistRepository watchlists, FilmDatabase films) {
        this.watchlists = watchlists;
        this.films = films;
    }

    public List<Film> candidates(String title) {
        return films.search(title, null);
    }

    public void choose(OwnerId owner, ItemId item, TmdbId choice) {
        Film film = films.find(choice).orElseThrow(() -> new UnknownFilmException(choice));
        var watchlist = watchlists.of(owner);
        watchlist.matchByHand(item, film);
        watchlists.save(watchlist);
    }
}
