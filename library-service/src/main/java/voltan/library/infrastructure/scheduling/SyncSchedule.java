package voltan.library.infrastructure.scheduling;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import voltan.library.application.SyncCatalogue;
import voltan.library.domain.MediaServerUnavailableException;
import voltan.library.domain.SuspiciousCatalogueException;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "voltan.library.scheduled", matchIfMissing = true)
class SyncSchedule {

    private static final Logger log = LoggerFactory.getLogger(SyncSchedule.class);

    private final SyncCatalogue syncCatalogue;

    SyncSchedule(SyncCatalogue syncCatalogue) {
        this.syncCatalogue = syncCatalogue;
    }

    @Scheduled(fixedDelayString = "${voltan.library.sync-interval}")
    void run() {
        try {
            syncCatalogue.sync();
        } catch (MediaServerUnavailableException | SuspiciousCatalogueException e) {
            log.warn("Library sync skipped, will retry on the next run: {}", e.getMessage());
        }
    }
}
