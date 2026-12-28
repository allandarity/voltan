package voltan.library.service;

import java.util.List;
import org.springframework.stereotype.Service;
import voltan.library.dto.AvailabilityResponse;
import voltan.library.dto.LibraryStatusResponse;
import voltan.library.dto.MovieResponse;
import voltan.library.entity.LibrarySync;
import voltan.library.entity.Movie;
import voltan.library.repository.LibrarySyncRepository;
import voltan.library.repository.MovieRepository;

/** Answers from our own copy of the catalogue, so it works while the media server is down. */
@Service
public class LibraryService {

    private final MovieRepository movies;
    private final LibrarySyncRepository syncs;

    LibraryService(MovieRepository movies, LibrarySyncRepository syncs) {
        this.movies = movies;
        this.syncs = syncs;
    }

    public List<MovieResponse> listMovies() {
        return movies.findAllByOrderByTitleAscYearAsc().stream().map(LibraryService::toResponse).toList();
    }

    /** @throws NeverSyncedException until the first sync has finished */
    public LibraryStatusResponse getStatus() {
        return syncs.findLatest().map(LibraryService::toResponse).orElseThrow(NeverSyncedException::new);
    }

    public AvailabilityResponse checkAvailability(List<Integer> tmdbIds) {
        return new AvailabilityResponse(movies.findTmdbIdsIn(tmdbIds.toArray(Integer[]::new)));
    }

    private static LibraryStatusResponse toResponse(LibrarySync lastSync) {
        return new LibraryStatusResponse(lastSync.source(), lastSync.movieCount(), lastSync.finishedAt());
    }

    private static MovieResponse toResponse(Movie movie) {
        return new MovieResponse(movie.id(), movie.title(), movie.year(), movie.tmdbId(), movie.imdbId());
    }
}
