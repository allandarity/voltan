package voltan.requests.controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import voltan.common.security.CurrentUser;
import voltan.requests.api.RequestsApi;
import voltan.requests.dto.DecisionRequest;
import voltan.requests.dto.FilmCandidateResponse;
import voltan.requests.dto.FilmRequestResponse;
import voltan.requests.dto.NewRequest;
import voltan.requests.dto.RequestOutcomeResponse;
import voltan.requests.service.FilmLookupService;
import voltan.requests.service.RequestService;

@RestController
class RequestController implements RequestsApi {

    private final RequestService requestService;
    private final FilmLookupService lookupService;

    RequestController(RequestService requestService, FilmLookupService lookupService) {
        this.requestService = requestService;
        this.lookupService = lookupService;
    }

    @Override
    public ResponseEntity<List<FilmRequestResponse>> listRequests() {
        return ResponseEntity.ok(requestService.listRequests(CurrentUser.get()));
    }

    @Override
    public ResponseEntity<List<FilmCandidateResponse>> lookUpFilm(String link) {
        return ResponseEntity.ok(lookupService.lookUp(link));
    }

    @Override
    public ResponseEntity<RequestOutcomeResponse> requestFilm(NewRequest request) {
        return ResponseEntity.ok(requestService.requestFilm(CurrentUser.get(), request.getTmdbId()));
    }

    @Override
    public ResponseEntity<Void> withdrawRequest(Integer tmdbId) {
        requestService.withdraw(CurrentUser.get(), tmdbId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<Void> decideRequest(Integer tmdbId, DecisionRequest request) {
        requestService.decide(tmdbId, request.getVerdict());
        return ResponseEntity.noContent().build();
    }
}
