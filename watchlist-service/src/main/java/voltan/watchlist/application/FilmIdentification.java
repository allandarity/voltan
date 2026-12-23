package voltan.watchlist.application;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import voltan.watchlist.domain.Film;
import voltan.watchlist.domain.FilmDatabaseUnavailableException;
import voltan.watchlist.domain.FilmMatcher;
import voltan.watchlist.domain.LetterboxdUri;
import voltan.watchlist.domain.ListedFilm;

/** Identifies many films at once. One failed lookup does not fail the rest. */
@Component
class FilmIdentification {

    private static final Logger log = LoggerFactory.getLogger(FilmIdentification.class);

    /** Enough to import a long list quickly while staying polite to TMDB. */
    private static final int PARALLEL_LOOKUPS = 8;

    record Identified(Map<LetterboxdUri, Film> films, int failures) {
    }

    private final FilmMatcher matcher;

    FilmIdentification(FilmMatcher matcher) {
        this.matcher = matcher;
    }

    Identified identify(Collection<ListedFilm> listedFilms) {
        var lookups = new LinkedHashMap<ListedFilm, Future<Optional<Film>>>();
        try (var executor = Executors.newFixedThreadPool(PARALLEL_LOOKUPS, Thread.ofVirtual().factory())) {
            listedFilms.forEach(listed -> lookups.put(listed, executor.submit(() -> matcher.match(listed))));
        }
        var found = new LinkedHashMap<LetterboxdUri, Film>();
        int failures = 0;
        for (var lookup : lookups.entrySet()) {
            try {
                lookup.getValue().get().ifPresent(film -> found.put(lookup.getKey().uri(), film));
            } catch (ExecutionException e) {
                // Only an outage is expected here. Anything else is a bug and must not pass for "no match".
                if (!(e.getCause() instanceof FilmDatabaseUnavailableException)) {
                    throw new IllegalStateException("Could not identify " + lookup.getKey().title(), e.getCause());
                }
                failures++;
                log.warn("Lookup failed for '{}': {}", lookup.getKey().title(), e.getCause().getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while identifying films", e);
            }
        }
        return new Identified(found, failures);
    }
}
