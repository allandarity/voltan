package voltan.requests.application;

import org.springframework.stereotype.Service;
import voltan.requests.domain.FilmRequest;
import voltan.requests.domain.NoSuchRequestException;
import voltan.requests.domain.Person;
import voltan.requests.domain.RequestQueue;
import voltan.requests.domain.TmdbId;

@Service
public class WithdrawRequest {

    private final RequestQueue queue;

    public WithdrawRequest(RequestQueue queue) {
        this.queue = queue;
    }

    public void withdraw(Person person, TmdbId film) {
        FilmRequest request = queue.find(film).filter(found -> found.isSupportedBy(person))
                .orElseThrow(() -> new NoSuchRequestException(film));
        if (request.leave(person)) {
            queue.save(request);
        } else {
            queue.remove(request);
        }
    }
}
