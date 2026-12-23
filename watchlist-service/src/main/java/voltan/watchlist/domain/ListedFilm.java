package voltan.watchlist.domain;

import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/** A film as someone listed it on Letterboxd, before we know which film it is. */
public record ListedFilm(LetterboxdUri uri, FilmTitle title, @Nullable Integer year, @Nullable LocalDate addedOn) {
}
