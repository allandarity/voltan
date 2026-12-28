package voltan.watchlist.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import voltan.common.film.Film;
import voltan.common.film.FilmClientException;
import voltan.watchlist.parser.ListedFilm;

class FilmIdentificationServiceTest {

    private final FilmMatcher matcher = mock(FilmMatcher.class);
    private final FilmIdentificationService identification = new FilmIdentificationService(matcher);
    private final ListedFilm heat = listed("Heat");
    private final ListedFilm dune = listed("Dune");

    private static ListedFilm listed(String title) {
        return new ListedFilm("https://boxd.it/" + title, title, 2000, null);
    }

    @Test
    void countsOutagesAndKeepsTheFilmsThatWereFound() {
        var film = new Film(949, "Heat", null, 1995, null, 0);
        when(matcher.match(heat)).thenReturn(Optional.of(film));
        when(matcher.match(dune)).thenThrow(new FilmClientException("down", null));

        var identified = identification.identify(List.of(heat, dune));

        assertThat(identified.films()).containsOnlyKeys(heat.letterboxdUri());
        assertThat(identified.failures()).isEqualTo(1);
    }

    @Test
    void aBugIsNotMistakenForAFilmWithoutAMatch() {
        when(matcher.match(any())).thenThrow(new StackOverflowError());
        assertThatThrownBy(() -> identification.identify(List.of(heat))).isInstanceOf(IllegalStateException.class);
    }
}
