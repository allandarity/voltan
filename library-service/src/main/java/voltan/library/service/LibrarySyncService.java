package voltan.library.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.LinkedHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import voltan.library.client.MediaServerCatalogue;
import voltan.library.client.MediaServerClient;
import voltan.library.dto.SyncResponse;
import voltan.library.entity.LibrarySync;
import voltan.library.entity.Movie;
import voltan.library.repository.LibrarySyncRepository;
import voltan.library.repository.MovieRepository;

/** Replaces our copy of the catalogue with what the media server has now. */
@Service
public class LibrarySyncService {

    private static final Logger log = LoggerFactory.getLogger(LibrarySyncService.class);

    private final MediaServerClient mediaServer;
    private final MovieRepository movies;
    private final LibrarySyncRepository syncs;
    private final TransactionTemplate transaction;

    LibrarySyncService(MediaServerClient mediaServer, MovieRepository movies, LibrarySyncRepository syncs,
                       TransactionTemplate transaction) {
        this.mediaServer = mediaServer;
        this.movies = movies;
        this.syncs = syncs;
        this.transaction = transaction;
    }

    /** One at a time, so a slow scheduled sync cannot overwrite a newer manual one. */
    public synchronized SyncResponse sync() {
        MediaServerCatalogue catalogue = mediaServer.fetchCatalogue();
        ensureNotSuddenlyEmpty(catalogue);
        // The transaction starts after the media server has answered, and nobody sees a half-filled catalogue
        LibrarySync sync = transaction.execute(status -> replaceWith(catalogue));
        log.info("Synced {} movies from {}", sync.movieCount(), sync.source());
        return toResponse(sync);
    }

    /**
     * An empty answer from a server that had films is usually an unmounted drive or a rescan in progress, not someone
     * deleting everything.
     */
    private void ensureNotSuddenlyEmpty(MediaServerCatalogue catalogue) {
        boolean hadFilms = syncs.findLatest()
                .filter(last -> last.source().equals(catalogue.source()) && last.movieCount() > 0).isPresent();
        if (hadFilms && catalogue.movies().isEmpty()) {
            throw new SuspiciousCatalogueException(catalogue.source());
        }
    }

    private LibrarySync replaceWith(MediaServerCatalogue catalogue) {
        // A film can be on two pages when the media server changes while it is being read
        var distinct = new LinkedHashMap<String, Movie>();
        catalogue.movies().forEach(movie -> distinct.putIfAbsent(movie.id(), movie));
        Collection<Movie> found = distinct.values();
        movies.deleteAll();
        movies.saveAll(found);
        syncs.deleteAll();
        return syncs.save(new LibrarySync(catalogue.source(), found.size(), Instant.now().truncatedTo(ChronoUnit.MILLIS)));
    }

    static SyncResponse toResponse(LibrarySync sync) {
        return new SyncResponse(sync.source(), sync.movieCount(), sync.finishedAt());
    }
}
