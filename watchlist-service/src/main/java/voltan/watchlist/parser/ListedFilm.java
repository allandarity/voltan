package voltan.watchlist.parser;

import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/** A film as someone listed it, before we know which film it is. */
public record ListedFilm(String letterboxdUri, String title, @Nullable Integer year, @Nullable LocalDate addedOn) {
}
