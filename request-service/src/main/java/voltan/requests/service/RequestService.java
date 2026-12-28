package voltan.requests.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import voltan.common.data.ConcurrentChangeException;
import voltan.common.film.Film;
import voltan.common.film.FilmClient;
import voltan.common.security.CurrentUser;
import voltan.requests.dto.FilmRequestResponse;
import voltan.requests.dto.RequestOutcome;
import voltan.requests.dto.RequestOutcomeResponse;
import voltan.requests.dto.RequestStatus;
import voltan.requests.dto.Verdict;
import voltan.requests.entity.Decision;
import voltan.requests.entity.FilmRequest;
import voltan.requests.entity.Supporter;
import voltan.requests.repository.FilmRequestRepository;

@Service
public class RequestService {

    /** Two people asking at once is fine: whoever comes second joins the first. */
    private static final int ATTEMPTS = 5;

    /** What still needs a decision comes first, and within that whoever has waited longest. */
    private static final Comparator<FilmRequestResponse> QUEUE_ORDER =
            Comparator.comparing((FilmRequestResponse request) -> request.getStatus() != RequestStatus.PENDING)
                    .thenComparing(FilmRequestResponse::getRequestedAt);

    private final FilmRequestRepository requests;
    private final FilmClient films;
    private final HoldingsService holdings;

    RequestService(FilmRequestRepository requests, FilmClient films, HoldingsService holdings) {
        this.requests = requests;
        this.films = films;
        this.holdings = holdings;
    }

    public List<FilmRequestResponse> listRequests(CurrentUser viewer) {
        List<FilmRequest> all = requests.findAll();
        Set<Integer> held = holdings.heldAmong(all.stream().map(FilmRequest::tmdbId).collect(Collectors.toSet()));
        return all.stream().map(request -> RequestMapper.toResponse(request, held, viewer)).sorted(QUEUE_ORDER).toList();
    }

    public RequestOutcomeResponse requestFilm(CurrentUser user, int tmdbId) {
        if (holdings.heldAmong(Set.of(tmdbId)).contains(tmdbId)) {
            return new RequestOutcomeResponse(RequestOutcome.ALREADY_AVAILABLE);
        }
        for (int attempt = 1; ; attempt++) {
            try {
                return new RequestOutcomeResponse(requestOrJoin(user, tmdbId));
            } catch (ConcurrentChangeException e) {
                if (attempt == ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    private RequestOutcome requestOrJoin(CurrentUser user, int tmdbId) {
        var supporter = new Supporter(user.id(), user.name(), Instant.now());
        Optional<FilmRequest> existing = requests.findById(tmdbId);
        if (existing.isPresent()) {
            join(existing.get(), supporter);
            return RequestOutcome.JOINED;
        }
        Film film = films.get(tmdbId);
        save(new FilmRequest(tmdbId, 0, film.title(), film.year(), film.posterPath(), Decision.PENDING,
                Set.of(supporter)));
        return RequestOutcome.REQUESTED;
    }

    private void join(FilmRequest request, Supporter supporter) {
        if (request.decision() == Decision.DECLINED) {
            throw new RequestDeclinedException(request.title());
        }
        // Asking twice changes nothing
        if (!request.isSupportedBy(supporter.userId())) {
            var supporters = new HashSet<>(request.supporters());
            supporters.add(supporter);
            save(request.withSupporters(supporters));
        }
    }

    /**
     * The request goes when nobody is left who wants the film. Not once it is declined: asking again would then start
     * a new request, and undo the admin's decision.
     */
    public void withdraw(CurrentUser user, int tmdbId) {
        FilmRequest request = requests.findById(tmdbId).filter(found -> found.isSupportedBy(user.id()))
                .orElseThrow(() -> new RequestNotFoundException(tmdbId));
        if (request.decision() == Decision.DECLINED) {
            throw new RequestDeclinedException(request.title());
        }
        Set<Supporter> others = request.supporters().stream()
                .filter(supporter -> !supporter.userId().equals(user.id())).collect(Collectors.toSet());
        if (others.isEmpty()) {
            ConcurrentChangeException.detect(() -> requests.delete(request));
        } else {
            save(request.withSupporters(others));
        }
    }

    /** An admin may change their mind either way. */
    public void decide(int tmdbId, Verdict verdict) {
        FilmRequest request = requests.findById(tmdbId).orElseThrow(() -> new RequestNotFoundException(tmdbId));
        save(request.withDecision(switch (verdict) {
            case APPROVE -> Decision.APPROVED;
            case DECLINE -> Decision.DECLINED;
        }));
    }

    private void save(FilmRequest request) {
        ConcurrentChangeException.detect(() -> requests.save(request));
    }
}
