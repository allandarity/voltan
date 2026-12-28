package voltan.requests.service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import voltan.common.film.Film;
import voltan.common.security.CurrentUser;
import voltan.requests.dto.FilmRequestResponse;
import voltan.requests.dto.RequestStatus;
import voltan.requests.dto.RequestedFilmResponse;
import voltan.requests.entity.FilmRequest;
import voltan.requests.entity.Supporter;

final class RequestMapper {

    private RequestMapper() {
    }

    static FilmRequestResponse toResponse(FilmRequest request, Set<Integer> held, CurrentUser viewer) {
        List<Supporter> supporters = request.supporters().stream()
                .sorted(Comparator.comparing(Supporter::requestedAt)).toList();
        List<String> names = viewer.admin() ? supporters.stream().map(Supporter::name).toList() : null;
        var film = new RequestedFilmResponse(request.tmdbId(), request.title(), request.year(), request.posterPath());
        return new FilmRequestResponse(film, statusOf(request, held), supporters.getFirst().requestedAt(),
                request.isSupportedBy(viewer.id()), supporters.size(), names);
    }

    static RequestedFilmResponse toResponse(Film film) {
        return new RequestedFilmResponse(film.tmdbId(), film.title(), film.year(), film.posterPath());
    }

    /** The admin's decision, until the film is actually there. */
    static RequestStatus statusOf(FilmRequest request, Set<Integer> held) {
        if (held.contains(request.tmdbId())) {
            return RequestStatus.AVAILABLE;
        }
        return switch (request.decision()) {
            case PENDING -> RequestStatus.PENDING;
            case APPROVED -> RequestStatus.APPROVED;
            case DECLINED -> RequestStatus.DECLINED;
        };
    }
}
