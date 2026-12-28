package voltan.requests.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import voltan.common.film.Film;
import voltan.common.film.FilmClient;
import voltan.requests.client.LetterboxdShortLinkClient;
import voltan.requests.dto.CandidateResponse;
import voltan.requests.dto.RequestStatus;
import voltan.requests.entity.FilmRequest;
import voltan.requests.repository.FilmRequestRepository;

/** Finds the films a link or title could mean. The person confirms which one before anything is requested. */
@Service
public class FilmLookupService {

    private final LetterboxdShortLinkClient shortLinks;
    private final FilmClient films;
    private final FilmRequestRepository requests;
    private final HoldingsService holdings;

    FilmLookupService(LetterboxdShortLinkClient shortLinks, FilmClient films, FilmRequestRepository requests,
                      HoldingsService holdings) {
        this.shortLinks = shortLinks;
        this.films = films;
        this.requests = requests;
        this.holdings = holdings;
    }

    /** @throws UnrecognisedLinkException for a link to anything but a film on Letterboxd */
    public List<CandidateResponse> lookUp(String input) {
        List<Film> found = find(FilmReference.parse(input));
        Set<Integer> ids = found.stream().map(Film::tmdbId).collect(Collectors.toSet());
        Set<Integer> held = holdings.heldAmong(ids);
        Map<Integer, FilmRequest> requested = requests.findAllById(ids).stream()
                .collect(Collectors.toMap(FilmRequest::tmdbId, Function.identity()));
        return found.stream()
                .map(film -> new CandidateResponse(RequestMapper.toResponse(film),
                        statusOf(film, requested.get(film.tmdbId()), held)))
                .toList();
    }

    /** Null when nobody has asked for the film and we do not have it. */
    private static @Nullable RequestStatus statusOf(Film film, @Nullable FilmRequest request, Set<Integer> held) {
        if (request != null) {
            return RequestMapper.statusOf(request, held);
        }
        return held.contains(film.tmdbId()) ? RequestStatus.AVAILABLE : null;
    }

    private List<Film> find(FilmReference reference) {
        return switch (reference) {
            case FilmReference.Page page -> page.searches().stream()
                    .map(search -> films.search(search.title(), search.year()))
                    .filter(results -> !results.isEmpty())
                    .findFirst().orElse(List.of());
            // A short word can be a code or a title. When it is no code, it was a title.
            case FilmReference.ShortLink link -> follow(link).map(this::find)
                    .orElseGet(() -> films.search(link.code(), null));
            case FilmReference.Title title -> films.search(title.text(), null);
        };
    }

    /** Empty when the link leads to something that is not a film. */
    private Optional<FilmReference> follow(FilmReference.ShortLink link) {
        try {
            return shortLinks.findTarget(link.code()).map(FilmReference::parse)
                    .filter(FilmReference.Page.class::isInstance);
        } catch (UnrecognisedLinkException e) {
            return Optional.empty();
        }
    }
}
