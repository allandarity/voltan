package voltan.requests.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import voltan.requests.service.FilmReference.Page;
import voltan.requests.service.FilmReference.Search;
import voltan.requests.service.FilmReference.ShortLink;
import voltan.requests.service.FilmReference.Title;
import voltan.requests.service.FilmReference.TitleOrCode;

class FilmReferenceTest {

    @ParameterizedTest
    @CsvSource({
            "https://letterboxd.com/film/lady-bird/, lady-bird",
            "http://www.letterboxd.com/film/dune-2021, dune-2021",
            "letterboxd.com/film/heat-1995/reviews/, heat-1995",
            "https://letterboxd.com/sam/film/lady-bird/1/?utm=x, lady-bird",
            "' https://Letterboxd.com/Film/Heat-1995 ', heat-1995",
            "heat-1995, heat-1995"})
    void readsFilmPages(String input, String slug) {
        assertThat(FilmReference.parse(input)).isEqualTo(new Page(slug));
    }

    @ParameterizedTest
    @CsvSource({"https://boxd.it/dGNE, dGNE", "boxd.it/2aHi/, 2aHi"})
    void readsShortLinksWithoutChangingTheirCase(String input, String code) {
        assertThat(FilmReference.parse(input)).isEqualTo(new ShortLink(code));
    }

    @ParameterizedTest
    @ValueSource(strings = {"dGNE", "Tenet", "Up"})
    void aShortWordCanBeEither(String input) {
        assertThat(FilmReference.parse(input)).isEqualTo(new TitleOrCode(input));
    }

    @Test
    void anythingElseIsATitle() {
        assertThat(FilmReference.parse("Lady Bird")).isEqualTo(new Title("Lady Bird"));
        assertThat(FilmReference.parse("Amélie")).isEqualTo(new Title("Amélie"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://example.com/film/heat/", "https://letterboxd.com/sam/list/best/",
            "https://letterboxd.com.evil.test/film/heat/", "http://localhost:8081/film/x"})
    void refusesOtherLinks(String input) {
        assertThatThrownBy(() -> FilmReference.parse(input)).isInstanceOf(UnrecognisedLinkException.class);
    }

    @Test
    void aNumberAtTheEndIsTriedAsAYearFirst() {
        assertThat(new Page("dune-2021").searches()).startsWith(new Search("dune", 2021));
        assertThat(new Page("blade-runner-2049").searches())
                .containsExactly(new Search("blade runner", 2049), new Search("blade runner 2049", null));
        assertThat(new Page("lady-bird").searches()).containsExactly(new Search("lady bird", null));
    }
}
