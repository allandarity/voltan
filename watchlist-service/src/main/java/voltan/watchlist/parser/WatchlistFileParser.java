package voltan.watchlist.parser;

import java.util.List;

/** Reads an exported watchlist. Letterboxd is the only format so far. */
public interface WatchlistFileParser {

    /** @throws UnreadableWatchlistException when the file is not a usable export */
    List<ListedFilm> parse(byte[] file);
}
