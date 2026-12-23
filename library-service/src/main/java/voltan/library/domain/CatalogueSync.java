package voltan.library.domain;

import java.time.Instant;

/** The last time our copy of the catalogue was brought up to date. */
public record CatalogueSync(String source, int movieCount, Instant finishedAt) {

    /**
     * An empty answer from a server that had films is usually an unmounted drive or a rescan in progress, not someone
     * deleting everything.
     */
    public void ensureCanBeReplacedBy(CatalogueSnapshot snapshot) {
        if (snapshot.movies().isEmpty() && movieCount > 0 && source.equals(snapshot.source())) {
            throw new SuspiciousCatalogueException(source);
        }
    }
}
