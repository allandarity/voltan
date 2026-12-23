package voltan.watchlist.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import voltan.watchlist.domain.Film;
import voltan.watchlist.domain.FilmDatabaseUnavailableException;
import voltan.watchlist.domain.FilmMatcher;
import voltan.watchlist.domain.FilmTitle;
import voltan.watchlist.domain.LetterboxdUri;
import voltan.watchlist.domain.ListedFilm;
import voltan.watchlist.domain.TmdbId;

class FilmIdentificationTest {

    private final FilmMatcher matcher = mock(FilmMatcher.class);
    private final FilmIdentification identification = new FilmIdentification(matcher);
    private final ListedFilm heat = listed("Heat");
    private final ListedFilm dune = listed("Dune");

    private static ListedFilm listed(String title) {
        return new ListedFilm(new LetterboxdUri("https://boxd.it/" + title), new FilmTitle(title), 2000, null);
    }

    @Test
    void countsOutagesAndKeepsTheFilmsThatWereFound() {
        var film = new Film(new TmdbId(949), new FilmTitle("Heat"), null, 1995, null, 0);
        when(matcher.match(heat)).thenReturn(Optional.of(film));
        when(matcher.match(dune)).thenThrow(new FilmDatabaseUnavailableException("down", null));

        var identified = identification.identify(List.of(heat, dune));

        assertThat(identified.films()).containsOnlyKeys(heat.uri());
        assertThat(identified.failures()).isEqualTo(1);
    }

    @Test
    void aBugIsNotMistakenForAFilmWithoutAMatch() {
        when(matcher.match(any())).thenThrow(new StackOverflowError());
        assertThatThrownBy(() -> identification.identify(List.of(heat))).isInstanceOf(IllegalStateException.class);
    }
}
