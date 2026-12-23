package voltan.requests.api;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import voltan.requests.application.ViewRequests;
import voltan.requests.domain.Person;
import voltan.requests.domain.RequestStatus;

/**
 * @param mine       whether the person asking is one of the supporters
 * @param supporters names, only for admins; everyone else sees how many there are
 */
record RequestResponse(FilmResponse film, RequestStatus status, Instant requestedAt, boolean mine, int supporterCount,
                       @Nullable List<String> supporters) {

    static RequestResponse from(ViewRequests.Entry entry, Person viewer, boolean admin) {
        var request = entry.request();
        var names = request.supporters().stream().map(supporter -> supporter.person().name()).toList();
        return new RequestResponse(FilmResponse.from(request.film()), entry.status(), request.requestedAt(),
                request.isSupportedBy(viewer), names.size(), admin ? names : null);
    }
}
