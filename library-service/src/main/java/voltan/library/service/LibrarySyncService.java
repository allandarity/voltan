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
import voltan.library.dto.LibrarySyncResponse;
import voltan.library.entity.LibrarySync;
import voltan.library.entity.Movie;
import voltan.library.repository.LibrarySyncRepository;
import voltan.library.repository.MovieRepository;

/** Replaces our copy of the catalogue with what the media server has now. */
@Service
public class LibrarySyncService {

    private static final Logger log = LoggerFactory.getLogger(LibrarySyncService.class);

    /** Losing this many at once, and more than half of them, is not someone tidying up. */
    private static final int SUSPICIOUS_LOSS = 20;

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

    /** For an admin, who can see for themselves that most films are really gone. */
    public LibrarySyncResponse sync() {
        return sync(false);
    }

    /** Also refuses a catalogue that lost most of its films, until an admin syncs by hand. */
    public LibrarySyncResponse syncUnattended() {
        return sync(true);
    }

    /** One at a time, so a slow scheduled sync cannot overwrite a newer manual one. */
    private synchronized LibrarySyncResponse sync(boolean unattended) {
        MediaServerCatalogue catalogue = mediaServer.fetchCatalogue();
        ensureBelievable(catalogue, unattended);
        // The transaction starts after the media server has answered, and nobody sees a half-filled catalogue
        LibrarySync sync = transaction.execute(status -> replaceWith(catalogue));
        log.info("Synced {} movies from {}", sync.movieCount(), sync.source());
        return toResponse(sync);
    }

    /**
     * An empty answer from a server that had films is usually an unmounted drive or a rescan in progress, not someone
     * deleting everything. When the films are on several drives, one of them can go missing.
     */
    private void ensureBelievable(MediaServerCatalogue catalogue, boolean unattended) {
        int now = catalogue.movies().size();
        int before = syncs.findLatest().filter(last -> last.source().equals(catalogue.source()))
                .map(LibrarySync::movieCount).orElse(0);
        boolean suddenlyEmpty = now == 0 && before > 0;
        boolean mostlyGone = before - now >= SUSPICIOUS_LOSS && now < before / 2;
        if (suddenlyEmpty || unattended && mostlyGone) {
            throw new SuspiciousCatalogueException(catalogue.source(), before, now);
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

    private static LibrarySyncResponse toResponse(LibrarySync sync) {
        return new LibrarySyncResponse(sync.source(), sync.movieCount(), sync.finishedAt());
    }
}
