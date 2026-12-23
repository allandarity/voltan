package voltan.library.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import voltan.library.application.SyncCatalogue;
import voltan.library.domain.Catalogue;
import voltan.library.domain.CatalogueSnapshot;
import voltan.library.domain.MediaServer;
import voltan.library.domain.MediaServerUnavailableException;
import voltan.library.domain.Movie;
import voltan.library.domain.MovieId;
import voltan.library.domain.TmdbId;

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
    SyncCatalogue syncCatalogue;
    @Autowired
    Catalogue catalogue;
    @MockitoBean
    MediaServer mediaServer;

    private void jellyfinHas(Movie... movies) {
        when(mediaServer.takeSnapshot()).thenReturn(new CatalogueSnapshot("jellyfin", List.of(movies)));
    }

    @BeforeEach
    void syncTwoFilms() {
        jellyfinHas(
                new Movie(new MovieId("a"), "Alien", 1979, new TmdbId(348), null), new Movie(new MovieId("b"), "Dune", 2021, new TmdbId(438631), null));
        syncCatalogue.sync();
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
        jellyfinHas(new Movie(new MovieId("a"), "Alien", 1979, new TmdbId(348), null));
        syncCatalogue.sync();
        assertThat(catalogue.movies()).extracting(Movie::title).containsExactly("Alien");
    }

    @Test
    void anEmptyAnswerDoesNotWipeTheCatalogue() {
        jellyfinHas();
        assertThatThrownBy(syncCatalogue::sync).hasMessageContaining("empty");
        assertThat(catalogue.movies()).hasSize(2);
    }

    @Test
    void onlyAdminsCanForceASync() throws Exception {
        mvc.perform(post("/api/library/sync").with(jwt())).andExpect(status().isForbidden());
        mvc.perform(post("/api/library/sync").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.movieCount").value(2));
    }

    @Test
    void aFailedSyncIsExplainedWithoutInternalDetails() throws Exception {
        when(mediaServer.takeSnapshot()).thenThrow(new MediaServerUnavailableException("http://10.0.0.1 refused", null));
        mvc.perform(post("/api/library/sync").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("Jellyfin can't be reached right now."));
    }

    @Test
    void anonymousCallsAreRejected() throws Exception {
        mvc.perform(get("/api/library/movies")).andExpect(status().isUnauthorized());
    }
}
