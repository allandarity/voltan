package voltan.watchlist.controller;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import voltan.common.security.CurrentUser;
import voltan.watchlist.api.WatchlistApi;
import voltan.watchlist.dto.FilmResponse;
import voltan.watchlist.dto.MatchRequest;
import voltan.watchlist.dto.WatchlistEntryResponse;
import voltan.watchlist.dto.WatchlistImportResponse;
import voltan.watchlist.service.WatchlistImportService;
import voltan.watchlist.service.WatchlistService;

@RestController
class WatchlistController implements WatchlistApi {

    private final WatchlistService watchlistService;
    private final WatchlistImportService importService;

    WatchlistController(WatchlistService watchlistService, WatchlistImportService importService) {
        this.watchlistService = watchlistService;
        this.importService = importService;
    }

    @Override
    public ResponseEntity<List<WatchlistEntryResponse>> getWatchlist() {
        return ResponseEntity.ok(watchlistService.getWatchlist(CurrentUser.get().id()));
    }

    @Override
    public ResponseEntity<WatchlistImportResponse> importWatchlist(MultipartFile file) {
        try {
            return ResponseEntity.ok(importService.importFile(CurrentUser.get().id(), file.getBytes()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public ResponseEntity<List<FilmResponse>> searchFilms(String query) {
        return ResponseEntity.ok(watchlistService.searchFilms(query));
    }

    @Override
    public ResponseEntity<Void> matchFilm(UUID id, MatchRequest request) {
        watchlistService.matchFilm(CurrentUser.get().id(), id, request.getTmdbId());
        return ResponseEntity.noContent().build();
    }
}
