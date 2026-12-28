package voltan.library.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import voltan.library.client.MediaServerCatalogue;
import voltan.library.client.MediaServerClient;
import voltan.library.client.MediaServerUnavailableException;
import voltan.library.entity.Movie;
import voltan.library.repository.LibrarySyncRepository;
import voltan.library.repository.MovieRepository;
import voltan.library.service.LibrarySyncService;

@SpringBootTest(properties = "voltan.library.scheduled=false")
@AutoConfigureMockMvc
@Testcontainers
class LibraryApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    MockMvc mvc;
    @Autowired
    LibrarySyncService syncService;
    @Autowired
    MovieRepository movies;
    @Autowired
    LibrarySyncRepository syncs;
    @MockitoBean
    MediaServerClient mediaServer;

    private void jellyfinHas(Movie... movies) {
        when(mediaServer.fetchCatalogue()).thenReturn(new MediaServerCatalogue("jellyfin", List.of(movies)));
    }

    @BeforeEach
    void syncTwoFilms() {
        jellyfinHas(
                new Movie("a", "Alien", 1979, 348, null),
                new Movie("b", "Dune", 2021, 438631, null));
        syncService.sync();
    }

    @Test
    void reportsWhichFilmsAreAvailable() throws Exception {
        mvc.perform(post("/api/library/availability").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tmdbIds\": [348, 438631, 999]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableTmdbIds", containsInAnyOrder(348, 438631)));
    }

    @Test
    void filmsRemovedFromJellyfinDisappear() {
        jellyfinHas(new Movie("a", "Alien", 1979, 348, null));
        syncService.sync();
        assertThat(movies.findAll()).extracting(Movie::title).containsExactly("Alien");
    }

    @Test
    void anEmptyAnswerDoesNotWipeTheCatalogue() {
        jellyfinHas();
        assertThatThrownBy(syncService::sync).hasMessageContaining("empty");
        assertThat(movies.findAll()).hasSize(2);
    }

    @Test
    void onlyAdminsCanForceASync() throws Exception {
        mvc.perform(post("/api/library/sync").with(jwt())).andExpect(status().isForbidden());
        mvc.perform(post("/api/library/sync").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.movieCount").value(2));
    }

    @Test
    void aFailedSyncIsExplainedWithoutInternalDetails() throws Exception {
        when(mediaServer.fetchCatalogue()).thenThrow(new MediaServerUnavailableException("http://10.0.0.1 refused", null));
        mvc.perform(post("/api/library/sync").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("Jellyfin can't be reached right now."));
    }

    @Test
    void anonymousCallsAreRejected() throws Exception {
        mvc.perform(get("/api/library/movies")).andExpect(status().isUnauthorized());
    }

    @Test
    void listsFilmsByTitleIncludingUnidentifiedOnes() throws Exception {
        jellyfinHas(new Movie("z", "Holiday", null, null, null), new Movie("a", "Alien", 1979, 348, "tt0078748"));
        syncService.sync();
        mvc.perform(get("/api/library/movies").with(jwt())).andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"jellyfinId": "a", "title": "Alien", "year": 1979, "tmdbId": 348, "imdbId": "tt0078748"},
                         {"jellyfinId": "z", "title": "Holiday", "year": null, "tmdbId": null, "imdbId": null}]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void reportsTheLastSyncOnceThereIsOne() throws Exception {
        mvc.perform(get("/api/library/status").with(jwt())).andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("jellyfin")).andExpect(jsonPath("$.movieCount").value(2))
                .andExpect(jsonPath("$.finishedAt").value(startsWith("20")));
        syncs.deleteAll();
        mvc.perform(get("/api/library/status").with(jwt())).andExpect(status().isNotFound());
    }

    @Test
    void aFilmListedTwiceIsKeptOnce() {
        var alien = new Movie("a", "Alien", 1979, 348, null);
        jellyfinHas(alien, alien);
        assertThat(syncService.sync().getMovieCount()).isEqualTo(1);
    }

    @Test
    void aLongWatchlistCanBeCheckedButNotAnEndlessOne() throws Exception {
        mvc.perform(availability(IntStream.rangeClosed(1, 20_000))).andExpect(status().isOk())
                .andExpect(jsonPath("$.availableTmdbIds", contains(348)));
        mvc.perform(availability(IntStream.rangeClosed(1, 20_001))).andExpect(status().isBadRequest());
        mvc.perform(availability(IntStream.of(0))).andExpect(status().isBadRequest());
        mvc.perform(availability(IntStream.empty())).andExpect(jsonPath("$.availableTmdbIds").isEmpty());
    }

    private static RequestBuilder availability(IntStream ids) {
        return post("/api/library/availability").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                .content(ids.mapToObj(String::valueOf).collect(Collectors.joining(",", "{\"tmdbIds\": [", "]}")));
    }
}
