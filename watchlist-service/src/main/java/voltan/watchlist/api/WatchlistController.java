package voltan.watchlist.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import voltan.watchlist.application.ImportWatchlist;
import voltan.watchlist.application.MatchFilmByHand;
import voltan.watchlist.application.ViewWatchlist;
import voltan.watchlist.domain.ItemId;
import voltan.watchlist.domain.OwnerId;
import voltan.watchlist.domain.TmdbId;

@RestController
@RequestMapping("/api/watchlist")
class WatchlistController {

    record MatchRequest(@NotNull @Positive Integer tmdbId) {
    }

    private final ViewWatchlist viewWatchlist;
    private final ImportWatchlist importWatchlist;
    private final MatchFilmByHand matchFilmByHand;

    WatchlistController(ViewWatchlist viewWatchlist, ImportWatchlist importWatchlist, MatchFilmByHand matchFilmByHand) {
        this.viewWatchlist = viewWatchlist;
        this.importWatchlist = importWatchlist;
        this.matchFilmByHand = matchFilmByHand;
    }

    @GetMapping
    List<EntryResponse> watchlist(@AuthenticationPrincipal Jwt user) {
        return viewWatchlist.view(owner(user)).stream().map(EntryResponse::from).toList();
    }

    @PostMapping("/import")
    ImportWatchlist.Result importFile(@AuthenticationPrincipal Jwt user, @RequestParam MultipartFile file)
            throws IOException {
        return importWatchlist.importFile(owner(user), file.getBytes());
    }

    @GetMapping("/films")
    List<FilmResponse> searchFilms(@RequestParam @NotBlank String query) {
        return matchFilmByHand.candidates(query).stream().map(FilmResponse::from).toList();
    }

    @PutMapping("/{id}/match")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void match(@AuthenticationPrincipal Jwt user, @PathVariable UUID id, @Valid @RequestBody MatchRequest request) {
        matchFilmByHand.choose(owner(user), new ItemId(id), new TmdbId(request.tmdbId()));
    }

    private static OwnerId owner(Jwt user) {
        return new OwnerId(user.getSubject());
    }
}
