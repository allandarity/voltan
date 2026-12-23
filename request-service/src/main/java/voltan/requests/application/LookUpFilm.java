package voltan.requests.application;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import voltan.requests.domain.Film;
import voltan.requests.domain.FilmDatabase;
import voltan.requests.domain.FilmReference;
import voltan.requests.domain.FilmRequest;
import voltan.requests.domain.RequestQueue;
import voltan.requests.domain.RequestStatus;
import voltan.requests.domain.ShortLinks;
import voltan.requests.domain.TmdbId;

/** Finds the films a link or title could mean. The person confirms which one before anything is requested. */
@Service
public class LookUpFilm {

    /** @param status null when nobody has asked for the film and we do not have it */
    public record Candidate(Film film, @Nullable RequestStatus status) {
    }

    private final ShortLinks shortLinks;
    private final FilmDatabase films;
    private final RequestQueue queue;
    private final Holdings holdings;

    public LookUpFilm(ShortLinks shortLinks, FilmDatabase films, RequestQueue queue, Holdings holdings) {
        this.shortLinks = shortLinks;
        this.films = films;
        this.queue = queue;
        this.holdings = holdings;
    }

    public List<Candidate> lookUp(String input) {
        List<Film> found = find(FilmReference.parse(input));
        Set<TmdbId> ids = found.stream().map(Film::id).collect(Collectors.toSet());
        Set<TmdbId> held = holdings.among(ids);
        Map<TmdbId, FilmRequest> requests = queue.findAll(ids).stream()
                .collect(Collectors.toMap(request -> request.film().id(), Function.identity()));
        return found.stream().map(film -> new Candidate(film, status(film, requests.get(film.id()), held))).toList();
    }

    private static @Nullable RequestStatus status(Film film, @Nullable FilmRequest request, Set<TmdbId> held) {
        if (request != null) {
            return RequestStatus.of(request, held);
        }
        return held.contains(film.id()) ? RequestStatus.AVAILABLE : null;
    }

    private List<Film> find(FilmReference reference) {
        return switch (reference) {
            case FilmReference.Page page -> page.searches().stream()
                    .map(search -> films.search(search.title(), search.year()))
                    .filter(results -> !results.isEmpty())
                    .findFirst().orElse(List.of());
            // A short word can be a code or a title. When it is no code, it was a title.
            case FilmReference.ShortLink link -> shortLinks.follow(link).map(this::find)
                    .orElseGet(() -> films.search(link.code(), null));
            case FilmReference.Title title -> films.search(title.text(), null);
        };
    }
}
