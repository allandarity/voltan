package voltan.library.controller;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import voltan.library.api.LibraryApi;
import voltan.library.dto.AvailabilityRequest;
import voltan.library.dto.AvailabilityResponse;
import voltan.library.dto.MovieResponse;
import voltan.library.dto.SyncResponse;
import voltan.library.service.LibraryService;
import voltan.library.service.LibrarySyncService;

@RestController
class LibraryController implements LibraryApi {

    private final LibraryService libraryService;
    private final LibrarySyncService syncService;

    LibraryController(LibraryService libraryService, LibrarySyncService syncService) {
        this.libraryService = libraryService;
        this.syncService = syncService;
    }

    @Override
    public List<MovieResponse> listMovies() {
        return libraryService.listMovies();
    }

    @Override
    public SyncResponse getStatus() {
        return libraryService.getStatus();
    }

    @Override
    public AvailabilityResponse checkAvailability(AvailabilityRequest request) {
        return libraryService.checkAvailability(request.getTmdbIds());
    }

    @Override
    @PreAuthorize("hasRole('admin')")
    public SyncResponse syncLibrary() {
        return syncService.sync();
    }
}
