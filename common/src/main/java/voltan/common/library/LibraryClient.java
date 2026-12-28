package voltan.common.library;

import java.util.List;
import java.util.Set;
import org.springframework.web.client.RestClientException;
import voltan.common.library.api.LibraryApi;
import voltan.common.library.dto.AvailabilityRequest;

/** Asks library-service what we have, on behalf of the signed-in user. */
public class LibraryClient {

    private final LibraryApi api;

    LibraryClient(LibraryApi api) {
        this.api = api;
    }

    /** @throws LibraryUnavailableException when it cannot say, which is not the same as having none of them */
    public Set<Integer> availableAmong(Set<Integer> tmdbIds) {
        if (tmdbIds.isEmpty()) {
            return Set.of();
        }
        try {
            return Set.copyOf(api.checkAvailability(new AvailabilityRequest(List.copyOf(tmdbIds))).getAvailableTmdbIds());
        } catch (RestClientException e) {
            throw new LibraryUnavailableException(e);
        }
    }
}
