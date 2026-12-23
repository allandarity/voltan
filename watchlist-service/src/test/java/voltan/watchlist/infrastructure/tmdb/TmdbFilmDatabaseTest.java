package voltan.watchlist.infrastructure.tmdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import voltan.watchlist.domain.Film;
import voltan.watchlist.domain.FilmDatabaseUnavailableException;
import voltan.watchlist.domain.FilmTitle;
import voltan.watchlist.domain.TmdbId;

class TmdbFilmDatabaseTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final TmdbFilmDatabase tmdb = new TmdbFilmDatabase(
            builder, new TmdbProperties("http://tmdb.test/3", "token"));

    @Test
    void encodesTitlesAndReadsResults() {
        server.expect(requestTo("http://tmdb.test/3/search/movie?query=Fast%20%26%20Furious&primary_release_year=2009"))
                .andExpect(header("Authorization", "Bearer token"))
                .andRespond(withSuccess("""
                        {"results": [
                          {"id": 13804, "title": "Fast & Furious", "original_title": "Fast & Furious",
                           "release_date": "2009-04-02", "poster_path": "/p.jpg", "vote_count": 7000},
                          {"id": 2, "title": "Unreleased", "original_title": "Unreleased", "release_date": ""}]}
                        """, MediaType.APPLICATION_JSON));
        assertThat(tmdb.search("Fast & Furious", 2009)).containsExactly(
                new Film(new TmdbId(13804), new FilmTitle("Fast & Furious"), new FilmTitle("Fast & Furious"), 2009,
                        "/p.jpg", 7000),
                new Film(new TmdbId(2), new FilmTitle("Unreleased"), new FilmTitle("Unreleased"), null, null, 0));
    }

    @Test
    void anUnknownIdIsEmpty() {
        server.expect(requestTo("http://tmdb.test/3/movie/1")).andRespond(withResourceNotFound());
        assertThat(tmdb.find(new TmdbId(1))).isEmpty();
    }

    @Test
    void beingTurnedAwayIsReportedInDomainTerms() {
        server.expect(requestTo("http://tmdb.test/3/movie/1")).andRespond(withTooManyRequests());
        assertThatThrownBy(() -> tmdb.find(new TmdbId(1))).isInstanceOf(FilmDatabaseUnavailableException.class);
    }
}
