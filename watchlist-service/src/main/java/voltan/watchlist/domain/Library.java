package voltan.watchlist.domain;

import java.util.Set;

/** What the household actually has. Throws {@link LibraryUnavailableException} when it cannot say. */
public interface Library {

    Set<TmdbId> heldAmong(Set<TmdbId> wanted);
}
