package voltan.requests.controller;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import voltan.common.security.CurrentUser;
import voltan.requests.api.RequestsApi;
import voltan.requests.dto.CandidateResponse;
import voltan.requests.dto.DecisionRequest;
import voltan.requests.dto.FilmRequestResponse;
import voltan.requests.dto.NewRequest;
import voltan.requests.dto.NewRequestResponse;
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
    public List<FilmRequestResponse> listRequests() {
        return requestService.listRequests(CurrentUser.get());
    }

    @Override
    public List<CandidateResponse> lookUpFilm(String link) {
        return lookupService.lookUp(link);
    }

    @Override
    public NewRequestResponse requestFilm(NewRequest request) {
        return requestService.requestFilm(CurrentUser.get(), request.getTmdbId());
    }

    @Override
    public void withdrawRequest(Integer tmdbId) {
        requestService.withdraw(CurrentUser.get(), tmdbId);
    }

    @Override
    @PreAuthorize("hasRole('admin')")
    public void decideRequest(Integer tmdbId, DecisionRequest request) {
        requestService.decide(tmdbId, request.getVerdict());
    }
}
