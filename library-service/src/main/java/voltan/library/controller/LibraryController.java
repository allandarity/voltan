package voltan.library.controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import voltan.library.api.LibraryApi;
import voltan.library.dto.AvailabilityRequest;
import voltan.library.dto.AvailabilityResponse;
import voltan.library.dto.LibraryStatusResponse;
import voltan.library.dto.LibrarySyncResponse;
import voltan.library.dto.MovieResponse;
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
    public ResponseEntity<List<MovieResponse>> listMovies() {
        return ResponseEntity.ok(libraryService.listMovies());
    }

    @Override
    public ResponseEntity<LibraryStatusResponse> getStatus() {
        return ResponseEntity.ok(libraryService.getStatus());
    }

    @Override
    public ResponseEntity<AvailabilityResponse> checkAvailability(AvailabilityRequest request) {
        return ResponseEntity.ok(libraryService.checkAvailability(request.getTmdbIds()));
    }

    @Override
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<LibrarySyncResponse> syncLibrary() {
        return ResponseEntity.ok(syncService.sync());
    }
}
