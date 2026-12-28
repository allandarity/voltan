package voltan.library.client;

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
import voltan.library.entity.Movie;

class JellyfinClientTest {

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

        var movies = new JellyfinClient(builder, new JellyfinProperties("http://jellyfin.test", "key")).fetchCatalogue().movies();

        assertThat(movies).containsExactly(
                new Movie("a", "Alien", 1979, 348, "tt0078748"),
                new Movie("b", "Holiday", null, null, null),
                new Movie("c", "Odd", null, null, null));
        server.verify();
    }

    @Test
    void reportsAnOutageInDomainTerms() {
        var builder = RestClient.builder();
        MockRestServiceServer.bindTo(builder).build().expect(anything()).andRespond(withServerError());
        var jellyfin = new JellyfinClient(builder, new JellyfinProperties("http://jellyfin.test", "key"));
        assertThatThrownBy(jellyfin::fetchCatalogue).isInstanceOf(MediaServerUnavailableException.class);
    }

    @Test
    void anAnswerWithoutFilmsInItIsAnOutage() {
        var builder = RestClient.builder();
        MockRestServiceServer.bindTo(builder).build().expect(anything()).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        var jellyfin = new JellyfinClient(builder, new JellyfinProperties("http://jellyfin.test", "key"));
        assertThatThrownBy(jellyfin::fetchCatalogue).isInstanceOf(MediaServerUnavailableException.class);
    }

    @Test
    void samplesAreUsedUntilAServerIsConfigured() {
        var config = new MediaServerConfig();
        assertThat(config.mediaServerClient(RestClient.builder(), new JellyfinProperties(" ", "")).fetchCatalogue())
                .satisfies(sample -> assertThat(sample.source()).isEqualTo("sample"))
                .satisfies(sample -> assertThat(sample.movies()).isNotEmpty());
        assertThat(config.mediaServerClient(RestClient.builder(), new JellyfinProperties("http://jellyfin.test", "key")))
                .isInstanceOf(JellyfinClient.class);
    }

    private static JellyfinClient jellyfinAnswering(String... pages) {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        for (String page : pages) {
            server.expect(anything()).andRespond(withSuccess(page, MediaType.APPLICATION_JSON));
        }
        return new JellyfinClient(builder, new JellyfinProperties("http://jellyfin.test", "key"));
    }

    @Test
    void oneBrokenEntryDoesNotStopTheRest() {
        var jellyfin = jellyfinAnswering("""
                {"TotalRecordCount": 3, "Items": [{"Id": "a", "Name": "Alien"}, {"Id": "b"}, {"Name": "No ID"}]}""");
        assertThat(jellyfin.fetchCatalogue().movies()).extracting(Movie::title).containsExactly("Alien");
    }

    @Test
    void anAnswerThatStopsHalfwayIsAnOutage() {
        var jellyfin = jellyfinAnswering("""
                {"TotalRecordCount": 3, "Items": [{"Id": "a", "Name": "Alien"}]}""", """
                {"TotalRecordCount": 3, "Items": []}""");
        assertThatThrownBy(jellyfin::fetchCatalogue).isInstanceOf(MediaServerUnavailableException.class)
                .hasMessageContaining("1 of 3");
    }
}
