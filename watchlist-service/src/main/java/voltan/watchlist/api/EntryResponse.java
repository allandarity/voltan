package voltan.watchlist.api;

import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import voltan.watchlist.application.ViewWatchlist;
import voltan.watchlist.domain.Availability;
import voltan.watchlist.domain.FilmMatch;
import voltan.watchlist.domain.ListedFilm;

record EntryResponse(ItemResponse film, Availability availability) {

    record ItemResponse(UUID id, String letterboxdUri, String title, @Nullable Integer year,
                        @Nullable LocalDate addedOn, @Nullable Integer tmdbId, @Nullable String posterPath) {
    }

    static EntryResponse from(ViewWatchlist.Entry entry) {
        ListedFilm listed = entry.item().listed();
        FilmMatch match = entry.item().match();
        return new EntryResponse(
                new ItemResponse(entry.item().id().value(), listed.uri().value(), listed.title().value(), listed.year(),
                        listed.addedOn(), match == null ? null : match.tmdbId().value(),
                        match == null ? null : match.posterPath()),
                entry.availability());
    }
}
