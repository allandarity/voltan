package voltan.watchlist.service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import voltan.common.film.Film;
import voltan.common.film.FilmClientException;
import voltan.watchlist.parser.ListedFilm;

/** Identifies many films at once. One failed lookup does not fail the rest. */
@Service
class FilmIdentificationService {

    private static final Logger log = LoggerFactory.getLogger(FilmIdentificationService.class);

    /** Enough to import a long list quickly while staying polite to TMDB. */
    private static final int PARALLEL_LOOKUPS = 8;

    /** @param films by Letterboxd link */
    record Identified(Map<String, Film> films, int failures) {
    }

    private final FilmMatcher matcher;

    FilmIdentificationService(FilmMatcher matcher) {
        this.matcher = matcher;
    }

    Identified identify(Collection<ListedFilm> listedFilms) {
        var lookups = new LinkedHashMap<ListedFilm, Future<Optional<Film>>>();
        try (var executor = Executors.newFixedThreadPool(PARALLEL_LOOKUPS, Thread.ofVirtual().factory())) {
            listedFilms.forEach(listed -> lookups.put(listed, executor.submit(() -> matcher.match(listed))));
        }
        var found = new LinkedHashMap<String, Film>();
        int failures = 0;
        for (var lookup : lookups.entrySet()) {
            ListedFilm listed = lookup.getKey();
            try {
                lookup.getValue().get().ifPresent(film -> found.put(listed.letterboxdUri(), film));
            } catch (ExecutionException e) {
                // Only an outage is expected here. Anything else is a bug and must not pass for "no match".
                if (!(e.getCause() instanceof FilmClientException)) {
                    throw new IllegalStateException("Could not identify " + listed.title(), e.getCause());
                }
                failures++;
                log.warn("Lookup failed for '{}': {}", listed.title(), e.getCause().getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while identifying films", e);
            }
        }
        return new Identified(found, failures);
    }
}
