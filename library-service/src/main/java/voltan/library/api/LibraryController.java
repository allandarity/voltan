package voltan.library.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import voltan.library.application.BrowseCatalogue;
import voltan.library.application.SyncCatalogue;
import voltan.library.domain.TmdbId;

@RestController
@RequestMapping("/api/library")
class LibraryController {

    record AvailabilityRequest(@NotNull @Size(max = 20_000) List<@NotNull @Positive Integer> tmdbIds) {
    }

    record AvailabilityResponse(List<Integer> availableTmdbIds) {
    }

    private final BrowseCatalogue browseCatalogue;
    private final SyncCatalogue syncCatalogue;

    LibraryController(BrowseCatalogue browseCatalogue, SyncCatalogue syncCatalogue) {
        this.browseCatalogue = browseCatalogue;
        this.syncCatalogue = syncCatalogue;
    }

    @GetMapping("/movies")
    List<MovieResponse> movies() {
        return browseCatalogue.movies().stream().map(MovieResponse::from).toList();
    }

    /** 404 until the first sync has finished. */
    @GetMapping("/status")
    ResponseEntity<SyncResponse> status() {
        return ResponseEntity.of(browseCatalogue.lastSync().map(SyncResponse::from));
    }

    /** A POST because a long watchlist would not fit in a query string. */
    @PostMapping("/availability")
    AvailabilityResponse availability(@Valid @RequestBody AvailabilityRequest request) {
        var wanted = request.tmdbIds().stream().map(TmdbId::new).toList();
        return new AvailabilityResponse(
                browseCatalogue.availableAmong(wanted).stream().map(TmdbId::value).sorted().toList());
    }

    @PostMapping("/sync")
    @PreAuthorize("hasRole('admin')")
    SyncResponse sync() {
        return SyncResponse.from(syncCatalogue.sync());
    }
}
