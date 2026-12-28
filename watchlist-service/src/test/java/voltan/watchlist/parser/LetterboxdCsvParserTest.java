package voltan.watchlist.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LetterboxdCsvParserTest {

    private static final String HEADER = "Date,Name,Year,Letterboxd URI\n";

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void readsQuotedTitlesAccentsAndAByteOrderMark() {
        var films = new LetterboxdCsvParser().parse(bytes("\uFEFF" + HEADER
                + "2025-01-04,\"Good, the Bad\",1966,https://boxd.it/a\r\n2025-01-05,Amélie,2001,https://boxd.it/b\r\n"));
        assertThat(films).containsExactly(
                new ListedFilm("https://boxd.it/a", "Good, the Bad", 1966,
                        LocalDate.of(2025, 1, 4)),
                new ListedFilm("https://boxd.it/b", "Amélie", 2001,
                        LocalDate.of(2025, 1, 5)));
    }

    @Test
    void toleratesMissingYearsAndSkipsDuplicatesAndIncompleteRows() {
        var films = new LetterboxdCsvParser().parse(bytes(HEADER
                + "2025-01-04,Untitled,,https://boxd.it/a\n2025-01-04,Untitled,,https://boxd.it/a\n2025-01-04,Short\n"));
        assertThat(films).singleElement().satisfies(film -> assertThat(film.year()).isNull());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "hello", "Date,Name,Rating\n2025-01-01,Dune,5\n", HEADER})
    void rejectsFilesThatAreNotAWatchlist(String text) {
        assertThatThrownBy(() -> new LetterboxdCsvParser().parse(bytes(text))).isInstanceOf(UnreadableWatchlistException.class);
    }

    @Test
    void aDateItCannotReadIsLeftOut() {
        var films = new LetterboxdCsvParser().parse(bytes(HEADER + "04/01/2025,Dune,2021,https://boxd.it/a\n"));
        assertThat(films).singleElement().satisfies(film -> assertThat(film.addedOn()).isNull());
    }
}
