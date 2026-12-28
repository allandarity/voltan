package voltan.watchlist.controller;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import voltan.common.data.ConcurrentChangeException;
import voltan.common.library.LibraryClient;
import voltan.common.library.LibraryUnavailableException;
import voltan.watchlist.entity.Watchlist;
import voltan.watchlist.repository.WatchlistRepository;

@SpringBootTest(properties = "voltan.tmdb.token=")
@AutoConfigureMockMvc
@Testcontainers
class WatchlistApiTest {

    private static final String DUNE = "2025-01-04,Dune,2021,https://boxd.it/dune\n";
    private static final String HEAT = "2025-01-03,Heat,1995,https://boxd.it/heat\n";
    private static final String OBSCURE = "2025-01-02,Obscure,2003,https://boxd.it/obscure\n";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    MockMvc mvc;
    @MockitoBean
    LibraryClient library;
    @Autowired
    WatchlistRepository watchlists;

    /** A new person for each test, so tests cannot see each other's films. */
    private final String userId = UUID.randomUUID().toString();
    private final RequestPostProcessor user = user(userId);

    private static RequestPostProcessor user(String id) {
        return jwt().jwt(token -> token.subject(id));
    }

    @BeforeEach
    void duneIsInTheLibrary() {
        when(library.availableAmong(any())).thenReturn(Set.of(438631));
    }

    private ResultActions upload(String rows) throws Exception {
        var file = new MockMultipartFile("file", "watchlist.csv", "text/csv",
                ("Date,Name,Year,Letterboxd URI\n" + rows).getBytes(StandardCharsets.UTF_8));
        return mvc.perform(multipart("/api/watchlist/import").file(file).with(user));
    }

    private ResultActions watchlist() throws Exception {
        return mvc.perform(get("/api/watchlist").with(user)).andExpect(status().isOk());
    }

    @Test
    void showsWhatIsAvailableMissingAndUnmatched() throws Exception {
        upload(DUNE + HEAT + OBSCURE).andExpect(status().isOk())
                .andExpect(jsonPath("$.films").value(3))
                .andExpect(jsonPath("$.unmatched").value(1));
        watchlist()
                .andExpect(jsonPath("$[0].film.title").value("Dune"))
                .andExpect(jsonPath("$[0].film.addedOn").value("2025-01-04"))
                .andExpect(jsonPath("$[0].availability").value("AVAILABLE"))
                .andExpect(jsonPath("$[1].availability").value("MISSING"))
                .andExpect(jsonPath("$[2].availability").value("UNMATCHED"));
    }

    @Test
    void uploadingAgainAddsRemovesAndKeepsManualMatches() throws Exception {
        upload(DUNE + OBSCURE);
        String json = watchlist().andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(json, "$[1].film.id");
        mvc.perform(put("/api/watchlist/{id}/match", id).with(user)
                .contentType(MediaType.APPLICATION_JSON).content("{\"tmdbId\": 348}")).andExpect(status().isNoContent());

        upload(HEAT + OBSCURE)
                .andExpect(jsonPath("$.added").value(1))
                .andExpect(jsonPath("$.removed").value(1))
                .andExpect(jsonPath("$.unmatched").value(0));
        watchlist()
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].film.title").value("Heat"))
                .andExpect(jsonPath("$[1].film.tmdbId").value(348));
    }

    @Test
    void peopleCannotSeeOrChangeEachOthersFilms() throws Exception {
        upload(DUNE);
        String json = watchlist().andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(json, "$[0].film.id");
        var stranger = user("stranger");
        mvc.perform(get("/api/watchlist").with(stranger)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(put("/api/watchlist/{id}/match", id).with(stranger)
                .contentType(MediaType.APPLICATION_JSON).content("{\"tmdbId\": 348}")).andExpect(status().isNotFound());
    }

    @Test
    void aLibraryOutageIsNotReportedAsMissingFilms() throws Exception {
        upload(DUNE);
        when(library.availableAmong(any())).thenThrow(new LibraryUnavailableException(new RuntimeException("down")));
        watchlist().andExpect(jsonPath("$[0].availability").value("UNKNOWN"));
    }

    @Test
    void explainsWhatIsWrongWithABadFile() throws Exception {
        var file = new MockMultipartFile("file", "x.csv", "text/csv", "a,b\n1,2\n".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/watchlist/import").file(file).with(user))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Letterboxd")));
    }

    @Test
    void aStaleCopyCannotOverwriteANewerOne() throws Exception {
        upload(DUNE);
        var stale = watchlists.findById(userId).orElseThrow();
        upload(HEAT);
        assertThatThrownBy(() -> ConcurrentChangeException.detect(() -> watchlists.save(stale)))
                .isInstanceOf(ConcurrentChangeException.class);
        watchlist().andExpect(jsonPath("$[0].film.title").value("Heat"));
    }

    @Test
    void anonymousCallsAreRejected() throws Exception {
        mvc.perform(get("/api/watchlist")).andExpect(status().isUnauthorized());
    }

    @Test
    void twoFirstUploadsAtOnceLeaveOneList() throws Exception {
        assertThatThrownBy(() -> ConcurrentChangeException.detect(() -> {
            var started = Watchlist.startedBy(userId);
            watchlists.save(started);
            watchlists.save(started);
        })).isInstanceOf(ConcurrentChangeException.class);
        upload(DUNE).andExpect(status().isOk());
    }

    @Test
    void newestFilmsComeFirstAndUndatedOnesLast() throws Exception {
        upload(",B,2000,https://boxd.it/b\n2020-01-01,Old,2000,https://boxd.it/old\n"
                + "2025-01-01,New,2000,https://boxd.it/new\n,A,2000,https://boxd.it/a\n");
        watchlist().andExpect(jsonPath("$[*].film.title", contains("New", "Old", "A", "B")));
    }

    @Test
    void aFilmThatStaysListedIsTheSameItemWithItsNewDetails() throws Exception {
        upload(DUNE);
        String id = JsonPath.read(watchlist().andReturn().getResponse().getContentAsString(), "$[0].film.id");
        upload("2025-06-06,Dune: Part One,2021,https://boxd.it/dune\n");
        watchlist().andExpect(jsonPath("$[0].film.id").value(id))
                .andExpect(jsonPath("$[0].film.title").value("Dune: Part One"))
                .andExpect(jsonPath("$[0].film.addedOn").value("2025-06-06"))
                .andExpect(jsonPath("$[0].film.tmdbId").value(438631));
    }

    @Test
    void candidatesCanBeSearchedByTitle() throws Exception {
        mvc.perform(get("/api/watchlist/films").param("query", "blade").with(user)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Blade Runner", "Blade Runner 2049")))
                .andExpect(jsonPath("$[0].originalTitle").value(nullValue()));
        mvc.perform(get("/api/watchlist/films").param("query", " ").with(user)).andExpect(status().isBadRequest());
    }

    @Test
    void aMatchHasToBeARealFilm() throws Exception {
        upload(DUNE);
        String id = JsonPath.read(watchlist().andReturn().getResponse().getContentAsString(), "$[0].film.id");
        mvc.perform(put("/api/watchlist/{id}/match", id).with(user)
                .contentType(MediaType.APPLICATION_JSON).content("{\"tmdbId\": 7}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/watchlist/{id}/match", id).with(user)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
    }
}
