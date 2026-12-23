package voltan.requests.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import voltan.requests.application.DecideRequest;
import voltan.requests.application.LookUpFilm;
import voltan.requests.application.RequestFilm;
import voltan.requests.application.ViewRequests;
import voltan.requests.application.WithdrawRequest;
import voltan.requests.domain.Decision;
import voltan.requests.domain.Person;
import voltan.requests.domain.RequestStatus;
import voltan.requests.domain.TmdbId;

@RestController
@RequestMapping("/api/requests")
class RequestController {

    record NewRequest(@NotNull @Positive Integer tmdbId) {
    }

    record NewRequestResponse(RequestFilm.Outcome outcome) {
    }

    record CandidateResponse(FilmResponse film, @Nullable RequestStatus status) {
    }

    enum Verdict {
        APPROVE(Decision.APPROVED), DECLINE(Decision.DECLINED);

        private final Decision decision;

        Verdict(Decision decision) {
            this.decision = decision;
        }
    }

    record DecisionRequest(@NotNull Verdict verdict) {
    }

    private final ViewRequests viewRequests;
    private final LookUpFilm lookUpFilm;
    private final RequestFilm requestFilm;
    private final WithdrawRequest withdrawRequest;
    private final DecideRequest decideRequest;

    RequestController(ViewRequests viewRequests, LookUpFilm lookUpFilm, RequestFilm requestFilm,
                      WithdrawRequest withdrawRequest, DecideRequest decideRequest) {
        this.viewRequests = viewRequests;
        this.lookUpFilm = lookUpFilm;
        this.requestFilm = requestFilm;
        this.withdrawRequest = withdrawRequest;
        this.decideRequest = decideRequest;
    }

    @GetMapping
    List<RequestResponse> requests(JwtAuthenticationToken user) {
        Person viewer = person(user);
        boolean admin = user.getAuthorities().stream().anyMatch(it -> "ROLE_admin".equals(it.getAuthority()));
        return viewRequests.view().stream().map(entry -> RequestResponse.from(entry, viewer, admin)).toList();
    }

    /** @param link a Letterboxd link, its short code, or a title */
    @GetMapping("/lookup")
    List<CandidateResponse> lookUp(@RequestParam @NotBlank @Size(max = 300) String link) {
        return lookUpFilm.lookUp(link).stream()
                .map(it -> new CandidateResponse(FilmResponse.from(it.film()), it.status())).toList();
    }

    @PostMapping
    NewRequestResponse request(JwtAuthenticationToken user, @Valid @RequestBody NewRequest request) {
        return new NewRequestResponse(requestFilm.request(person(user), new TmdbId(request.tmdbId())));
    }

    @DeleteMapping("/{tmdbId}/mine")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void withdraw(JwtAuthenticationToken user, @PathVariable @Positive int tmdbId) {
        withdrawRequest.withdraw(person(user), new TmdbId(tmdbId));
    }

    @PutMapping("/{tmdbId}/decision")
    @PreAuthorize("hasRole('admin')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void decide(@PathVariable @Positive int tmdbId, @Valid @RequestBody DecisionRequest request) {
        decideRequest.decide(new TmdbId(tmdbId), request.verdict().decision);
    }

    private static Person person(JwtAuthenticationToken user) {
        Jwt token = user.getToken();
        String name = token.getClaimAsString("name");
        if (name == null || name.isBlank()) {
            name = token.getClaimAsString("preferred_username");
        }
        return new Person(token.getSubject(), name == null ? "Someone" : name);
    }
}
