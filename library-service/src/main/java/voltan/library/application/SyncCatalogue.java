package voltan.library.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import voltan.library.domain.Catalogue;
import voltan.library.domain.CatalogueSnapshot;
import voltan.library.domain.CatalogueSync;
import voltan.library.domain.MediaServer;

@Service
public class SyncCatalogue {

    private static final Logger log = LoggerFactory.getLogger(SyncCatalogue.class);

    private final MediaServer mediaServer;
    private final Catalogue catalogue;

    public SyncCatalogue(MediaServer mediaServer, Catalogue catalogue) {
        this.mediaServer = mediaServer;
        this.catalogue = catalogue;
    }

    /** One at a time, so a slow scheduled sync cannot overwrite a newer manual one. */
    public synchronized CatalogueSync sync() {
        CatalogueSnapshot snapshot = mediaServer.takeSnapshot();
        catalogue.lastSync().ifPresent(last -> last.ensureCanBeReplacedBy(snapshot));
        CatalogueSync result = catalogue.replaceWith(snapshot);
        log.info("Synced {} movies from {}", result.movieCount(), result.source());
        return result;
    }
}
