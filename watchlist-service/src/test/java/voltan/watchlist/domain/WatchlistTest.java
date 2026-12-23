package voltan.watchlist.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WatchlistTest {

    private final Watchlist watchlist = Watchlist.emptyFor(new OwnerId("sam"));

    private static ListedFilm listed(String title, String addedOn) {
        return new ListedFilm(new LetterboxdUri("https://boxd.it/" + title), new FilmTitle(title), 2000,
                addedOn == null ? null : LocalDate.parse(addedOn));
    }

    private static Film film(int id) {
        return new Film(new TmdbId(id), new FilmTitle("Any"), null, 2000, "/p.jpg", 0);
    }

    private WatchlistItem item(String title) {
        return watchlist.newestFirst().stream()
                .filter(item -> item.listed().title().value().equals(title)).findFirst().orElseThrow();
    }

    @Test
    void anExportAddsAndRemovesFilms() {
        assertThat(watchlist.replaceWith(List.of(listed("Heat", null), listed("Dune", null))))
                .isEqualTo(new Watchlist.Changes(2, 0));
        assertThat(watchlist.replaceWith(List.of(listed("Heat", null), listed("Alien", null))))
                .isEqualTo(new Watchlist.Changes(1, 1));
    }

    @Test
    void aFilmThatStaysListedIsTheSameItemWithTheSameMatch() {
        watchlist.replaceWith(List.of(listed("Heat", null)));
        var before = item("Heat");
        watchlist.matchByHand(before.id(), film(949));

        watchlist.replaceWith(List.of(listed("Heat", "2025-01-01")));

        assertThat(item("Heat").id()).isEqualTo(before.id());
        assertThat(item("Heat").tmdbId()).contains(new TmdbId(949));
        assertThat(item("Heat").listed().addedOn()).isEqualTo("2025-01-01");
    }

    @Test
    void automaticMatchesNeverReplaceAChoiceMadeByHand() {
        watchlist.replaceWith(List.of(listed("Heat", null), listed("Dune", null)));
        watchlist.matchByHand(item("Heat").id(), film(1));

        watchlist.identify(Map.of(item("Heat").listed().uri(), film(2), item("Dune").listed().uri(), film(3)));

        assertThat(item("Heat").tmdbId()).contains(new TmdbId(1));
        assertThat(item("Dune").tmdbId()).contains(new TmdbId(3));
        assertThat(watchlist.unmatchedCount()).isZero();
    }

    @Test
    void onlyItsOwnItemsCanBeMatched() {
        assertThatThrownBy(() -> watchlist.matchByHand(ItemId.next(), film(1)))
                .isInstanceOf(ItemNotOnWatchlistException.class);
    }

    @Test
    void newestFilmsComeFirstAndUndatedOnesLast() {
        watchlist.replaceWith(List.of(listed("B", null), listed("Old", "2020-01-01"), listed("New", "2025-01-01"),
                listed("A", null)));
        assertThat(watchlist.newestFirst()).extracting(item -> item.listed().title().value())
                .containsExactly("New", "Old", "A", "B");
    }
}
