package voltan.library.api;

import java.time.Instant;
import voltan.library.domain.CatalogueSync;

record SyncResponse(String source, int movieCount, Instant finishedAt) {

    static SyncResponse from(CatalogueSync sync) {
        return new SyncResponse(sync.source(), sync.movieCount(), sync.finishedAt());
    }
}
