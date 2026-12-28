package voltan.common.film;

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

class TmdbClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final TmdbClient tmdb = new TmdbClient(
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
                new Film(13804, "Fast & Furious", "Fast & Furious", 2009,
                        "/p.jpg", 7000),
                new Film(2, "Unreleased", "Unreleased", null, null, 0));
    }

    @Test
    void anUnknownIdIsEmpty() {
        server.expect(requestTo("http://tmdb.test/3/movie/1")).andRespond(withResourceNotFound());
        assertThat(tmdb.find(1)).isEmpty();
    }

    @Test
    void beingTurnedAwayIsReportedInDomainTerms() {
        server.expect(requestTo("http://tmdb.test/3/movie/1")).andRespond(withTooManyRequests());
        assertThatThrownBy(() -> tmdb.find(1)).isInstanceOf(FilmClientException.class);
    }

    @Test
    void resultsWithoutATitleAreSkippedAndAnAnswerMayHaveNone() {
        server.expect(requestTo("http://tmdb.test/3/search/movie?query=x")).andRespond(withSuccess(
                "{\"results\": [{\"id\": 1}, {\"id\": 2, \"title\": \" \"}]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://tmdb.test/3/search/movie?query=y"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThat(tmdb.search("x", null)).isEmpty();
        assertThat(tmdb.search("y", null)).isEmpty();
    }

    @Test
    void askingForAnUnknownFilmFails() {
        server.expect(requestTo("http://tmdb.test/3/movie/1")).andRespond(withResourceNotFound());
        assertThatThrownBy(() -> tmdb.get(1)).isInstanceOf(UnknownFilmException.class);
    }

    @Test
    void samplesAreUsedUntilATokenIsConfigured() {
        var config = new FilmClientConfig();
        FilmClient samples = config.filmClient(RestClient.builder(), new TmdbProperties("http://tmdb.test/3", ""));
        assertThat(samples.search("dune", null)).extracting(Film::year).containsExactly(2021, 1984);
        assertThat(samples.search("dune", 1984)).extracting(Film::tmdbId).containsExactly(841);
        assertThat(samples.find(949)).isPresent();
        assertThat(config.filmClient(RestClient.builder(), new TmdbProperties("http://tmdb.test/3", "token")))
                .isInstanceOf(TmdbClient.class);
    }
}
