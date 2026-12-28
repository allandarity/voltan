package voltan.library.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import voltan.library.client.MediaServerUnavailableException;
import voltan.library.service.LibrarySyncService;
import voltan.library.service.SuspiciousCatalogueException;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "voltan.library.scheduled", matchIfMissing = true)
class LibrarySyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(LibrarySyncScheduler.class);

    private final LibrarySyncService syncService;

    LibrarySyncScheduler(LibrarySyncService syncService) {
        this.syncService = syncService;
    }

    @Scheduled(fixedDelayString = "${voltan.library.sync-interval}")
    void run() {
        try {
            syncService.syncUnattended();
        } catch (MediaServerUnavailableException | SuspiciousCatalogueException e) {
            log.warn("Library sync skipped, will retry on the next run: {}", e.getMessage());
        }
    }
}
