package voltan.watchlist.application;

import java.util.List;
import voltan.watchlist.domain.ListedFilm;

/** Reads an exported watchlist. Letterboxd is the only format so far. */
public interface WatchlistFileReader {

    /** @throws UnreadableWatchlistException when the file is not a usable export */
    List<ListedFilm> read(byte[] file);
}
