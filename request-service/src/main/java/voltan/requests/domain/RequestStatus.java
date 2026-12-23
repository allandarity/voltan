package voltan.requests.domain;

import java.util.Set;

/** What people see: the admin's decision, until the film is actually there. */
public enum RequestStatus {
    PENDING,
    APPROVED,
    DECLINED,
    AVAILABLE;

    public static RequestStatus of(FilmRequest request, Set<TmdbId> held) {
        return held.contains(request.film().id()) ? AVAILABLE : valueOf(request.decision().name());
    }
}
