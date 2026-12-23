package voltan.requests.application;

import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import voltan.requests.domain.Film;
import voltan.requests.domain.FilmDatabase;
import voltan.requests.domain.FilmRequest;
import voltan.requests.domain.Person;
import voltan.requests.domain.RequestChangedException;
import voltan.requests.domain.RequestQueue;
import voltan.requests.domain.TmdbId;

@Service
public class RequestFilm {

    public enum Outcome { REQUESTED, JOINED, ALREADY_AVAILABLE }

    /** Two people asking at once is fine: whoever comes second joins the first. */
    private static final int ATTEMPTS = 5;

    private final RequestQueue queue;
    private final FilmDatabase films;
    private final Holdings holdings;
    private final Clock clock;

    public RequestFilm(RequestQueue queue, FilmDatabase films, Holdings holdings, Clock clock) {
        this.queue = queue;
        this.films = films;
        this.holdings = holdings;
        this.clock = clock;
    }

    public Outcome request(Person person, TmdbId id) {
        if (holdings.among(Set.of(id)).contains(id)) {
            return Outcome.ALREADY_AVAILABLE;
        }
        for (int attempt = 1; ; attempt++) {
            try {
                return requestOrJoin(person, id);
            } catch (RequestChangedException e) {
                if (attempt == ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    private Outcome requestOrJoin(Person person, TmdbId id) {
        Optional<FilmRequest> existing = queue.find(id);
        if (existing.isPresent()) {
            existing.get().join(person, clock.instant());
            queue.save(existing.get());
            return Outcome.JOINED;
        }
        Film film = films.find(id).orElseThrow(() -> new UnknownFilmException(id));
        queue.save(FilmRequest.open(film, person, clock.instant()));
        return Outcome.REQUESTED;
    }
}
