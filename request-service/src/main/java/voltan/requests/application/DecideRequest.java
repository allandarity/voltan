package voltan.requests.application;

import org.springframework.stereotype.Service;
import voltan.requests.domain.Decision;
import voltan.requests.domain.FilmRequest;
import voltan.requests.domain.NoSuchRequestException;
import voltan.requests.domain.RequestQueue;
import voltan.requests.domain.TmdbId;

@Service
public class DecideRequest {

    private final RequestQueue queue;

    public DecideRequest(RequestQueue queue) {
        this.queue = queue;
    }

    public void decide(TmdbId film, Decision decision) {
        FilmRequest request = queue.find(film).orElseThrow(() -> new NoSuchRequestException(film));
        request.decide(decision);
        queue.save(request);
    }
}
