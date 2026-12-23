package voltan.library.infrastructure.mediaserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import voltan.library.domain.MediaServerUnavailableException;
import voltan.library.domain.Movie;
import voltan.library.domain.MovieId;
import voltan.library.domain.TmdbId;

class JellyfinMediaServerTest {

    @Test
    void readsEveryPageAndToleratesMissingIds() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(queryParam("startIndex", "0"))
                .andExpect(header("Authorization", "MediaBrowser Token=\"key\""))
                .andRespond(withSuccess("""
                        {"TotalRecordCount": 3, "Items": [
                          {"Id": "a", "Name": "Alien", "ProductionYear": 1979, "ProviderIds": {"Tmdb": "348", "Imdb": "tt0078748"}},
                          {"Id": "b", "Name": "Holiday", "ProviderIds": {}}]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(queryParam("startIndex", "2"))
                .andRespond(withSuccess("""
                        {"TotalRecordCount": 3, "Items": [{"Id": "c", "Name": "Odd", "ProviderIds": {"Tmdb": "n/a"}}]}
                        """, MediaType.APPLICATION_JSON));

        var movies = new JellyfinMediaServer(builder, new JellyfinProperties("http://jellyfin.test", "key")).takeSnapshot().movies();

        assertThat(movies).containsExactly(
                new Movie(new MovieId("a"), "Alien", 1979, new TmdbId(348), "tt0078748"),
                new Movie(new MovieId("b"), "Holiday", null, null, null),
                new Movie(new MovieId("c"), "Odd", null, null, null));
        server.verify();
    }

    @Test
    void reportsAnOutageInDomainTerms() {
        var builder = RestClient.builder();
        MockRestServiceServer.bindTo(builder).build().expect(anything()).andRespond(withServerError());
        var jellyfin = new JellyfinMediaServer(builder, new JellyfinProperties("http://jellyfin.test", "key"));
        assertThatThrownBy(jellyfin::takeSnapshot).isInstanceOf(MediaServerUnavailableException.class);
    }
}
