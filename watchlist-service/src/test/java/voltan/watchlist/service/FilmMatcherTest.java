package voltan.watchlist.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import voltan.common.film.Film;
import voltan.common.film.FilmClient;
import voltan.watchlist.parser.ListedFilm;

class FilmMatcherTest {

    private static Optional<Integer> match(String title, Integer year, Film... films) {
        var database = new FilmClient() {
            @Override
            public List<Film> search(String wanted, Integer wantedYear) {
                return List.of(films).stream().filter(f -> wantedYear == null || wantedYear.equals(f.year())).toList();
            }

            @Override
            public Optional<Film> find(int tmdbId) {
                return Optional.empty();
            }
        };
        var listed = new ListedFilm("https://boxd.it/x", title, year, null);
        return new FilmMatcher(database).match(listed).map(Film::tmdbId);
    }

    private static Film film(int id, String title, int year, int votes) {
        return new Film(id, title, null, year, null, votes);
    }

    @Test
    void theYearSeparatesRemakes() {
        Film[] things = {film(1091, "The Thing", 1982, 8000), film(60935, "The Thing", 2011, 4000)};
        assertThat(match("The Thing", 2011, things)).contains(60935);
        assertThat(match("The Thing", null, things)).isEmpty();
    }

    @Test
    void aWellKnownFilmBeatsAnObscureNamesakeFromTheSameYear() {
        assertThat(match("Arrival", 2016, film(472349, "Arrival", 2016, 9), film(329865, "Arrival", 2016, 20436)))
                .contains(329865);
    }

    @Test
    void neverGuessesBetweenComparableFilms() {
        assertThat(match("Twins", 2020, film(1, "Twins", 2020, 900), film(2, "Twins", 2020, 300))).isEmpty();
        assertThat(match("Twins", 2020, film(1, "Twins", 2020, 5), film(2, "Twins", 2020, 0))).isEmpty();
        assertThat(match("Blade Runner", 2017, film(1, "Blade Runner 2049", 2017, 9000))).isEmpty();
    }

    @Test
    void acceptsAYearThatIsOneOut() {
        assertThat(match("Slow Release", 2019, film(1, "Slow Release", 2020, 0))).isPresent();
        assertThat(match("Slow Release", 2018, film(1, "Slow Release", 2020, 0))).isEmpty();
    }

    @Test
    void ignoresAccentsAndPunctuationAndKnowsOriginalTitles() {
        assertThat(match("Wall-E", 2008, film(1, "WALL·E", 2008, 0))).isPresent();
        assertThat(match("Amelie", 2001, film(1, "Amélie", 2001, 0))).isPresent();
        assertThat(match("千と千尋の神隠し", 2001, new Film(1, "Spirited Away", "千と千尋の神隠し", 2001,
                null, 0))).isPresent();
    }

    @Test
    void titlesMadeOfSymbolsAreStillDifferent() {
        assertThat(match("$", 1971, film(1, "$", 1971, 0))).isPresent();
        assertThat(match("$", 1971, film(1, "!!!", 1971, 0))).isEmpty();
    }
}
