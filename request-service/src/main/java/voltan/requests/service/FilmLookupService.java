package voltan.requests.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import voltan.common.film.Film;
import voltan.common.film.FilmClient;
import voltan.requests.client.LetterboxdShortLinkClient;
import voltan.requests.dto.FilmCandidateResponse;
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
    public List<FilmCandidateResponse> lookUp(String input) {
        List<Film> found = find(FilmReference.parse(input));
        Set<Integer> ids = found.stream().map(Film::tmdbId).collect(Collectors.toSet());
        Set<Integer> held = holdings.heldAmong(ids);
        Map<Integer, FilmRequest> requested = requests.findAllById(ids).stream()
                .collect(Collectors.toMap(FilmRequest::tmdbId, Function.identity()));
        return found.stream()
                .map(film -> new FilmCandidateResponse(RequestMapper.toSummary(film),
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
            case FilmReference.ShortLink link -> follow(link.code())
                    .orElseGet(() -> searchTitle(link.code()));
            case FilmReference.TitleOrCode word -> findTitleOrCode(word.text());
            case FilmReference.Title title -> searchTitle(title.text());
        };
    }

    /**
     * Films with exactly this title come first, because many titles are also the code of an unrelated link:
     * boxd.it/Tenet leads to Horrible Bosses 2. Someone who does mean the link can paste all of it.
     */
    private List<Film> findTitleOrCode(String word) {
        List<Film> titled = searchTitle(word);
        boolean isTitle = !titled.isEmpty() && isCalled(word, titled.getFirst());
        return isTitle ? titled : follow(word).orElse(titled);
    }

    /** Films with exactly this title first, best known before others. TMDB puts Sex Drive before Drive. */
    private List<Film> searchTitle(String title) {
        Map<Boolean, List<Film>> found = films.search(title, null).stream()
                .collect(Collectors.partitioningBy(film -> isCalled(title, film)));
        return Stream.concat(
                found.get(true).stream().sorted(Comparator.comparingInt(Film::votes).reversed()),
                found.get(false).stream()).toList();
    }

    private static boolean isCalled(String title, Film film) {
        return title.equalsIgnoreCase(film.title()) || title.equalsIgnoreCase(film.originalTitle());
    }

    /** Empty when the link leads to something that is not a film. */
    private Optional<List<Film>> follow(String code) {
        try {
            return shortLinks.findTarget(code).map(FilmReference::parse)
                    .filter(FilmReference.Page.class::isInstance).map(this::find);
        } catch (UnrecognisedLinkException e) {
            return Optional.empty();
        }
    }
}
