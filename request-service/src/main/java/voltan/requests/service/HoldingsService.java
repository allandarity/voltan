package voltan.requests.service;

import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import voltan.common.library.LibraryClient;
import voltan.common.library.LibraryUnavailableException;

/** What the library has, as far as we can tell. Requests still work while it cannot be asked. */
@Service
class HoldingsService {

    private static final Logger log = LoggerFactory.getLogger(HoldingsService.class);

    private final LibraryClient library;

    HoldingsService(LibraryClient library) {
        this.library = library;
    }

    Set<Integer> heldAmong(Set<Integer> tmdbIds) {
        try {
            return library.availableAmong(tmdbIds);
        } catch (LibraryUnavailableException e) {
            log.warn(e.getMessage());
            return Set.of();
        }
    }
}
