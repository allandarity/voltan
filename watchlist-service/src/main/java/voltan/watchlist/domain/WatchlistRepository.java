package voltan.watchlist.domain;

public interface WatchlistRepository {

    /** Empty for someone who has not uploaded anything yet. */
    Watchlist of(OwnerId owner);

    /** @throws WatchlistChangedException when it was saved by someone else since it was loaded */
    void save(Watchlist watchlist);
}
