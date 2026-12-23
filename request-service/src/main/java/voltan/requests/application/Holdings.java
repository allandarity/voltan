package voltan.requests.application;

import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import voltan.requests.domain.Library;
import voltan.requests.domain.LibraryUnavailableException;
import voltan.requests.domain.TmdbId;

/** What the library has, as far as we can tell. Requests still work while it cannot be asked. */
@Component
class Holdings {

    private static final Logger log = LoggerFactory.getLogger(Holdings.class);

    private final Library library;

    Holdings(Library library) {
        this.library = library;
    }

    Set<TmdbId> among(Set<TmdbId> films) {
        try {
            return library.heldAmong(films);
        } catch (LibraryUnavailableException e) {
            log.warn(e.getMessage());
            return Set.of();
        }
    }
}
