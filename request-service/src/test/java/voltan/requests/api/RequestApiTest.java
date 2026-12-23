package voltan.requests.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import voltan.requests.application.RequestFilm;
import voltan.requests.domain.Film;
import voltan.requests.domain.FilmDatabase;
import voltan.requests.domain.Library;
import voltan.requests.domain.LibraryUnavailableException;
import voltan.requests.domain.Person;
import voltan.requests.domain.RequestQueue;
import voltan.requests.domain.ShortLinks;
import voltan.requests.domain.TmdbId;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class RequestApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    private static final TmdbId HEAT = new TmdbId(949);
    private static final RequestPostProcessor SAM = user("sam");
    private static final RequestPostProcessor ALEX = user("alex");
    private static final RequestPostProcessor ADMIN = jwt()
            .jwt(token -> token.subject("boss").claim("name", "boss"))
            .authorities(new SimpleGrantedAuthority("ROLE_admin"));

    @Autowired
    MockMvc mvc;
    @Autowired
    RequestQueue queue;
    @Autowired
    RequestFilm requestFilm;
    @MockitoBean
    FilmDatabase films;
    @MockitoBean
    Library library;
    @MockitoBean
    ShortLinks shortLinks;

    private static RequestPostProcessor user(String name) {
        return jwt().jwt(token -> token.subject(name).claim("name", name));
    }

    @BeforeEach
    void anEmptyQueueAndNothingInTheLibrary() {
        queue.all().forEach(queue::remove);
        var heat = new Film(HEAT, "Heat", 1995, "/heat.jpg");
        when(films.find(HEAT)).thenReturn(Optional.of(heat));
        when(films.search("heat", 1995)).thenReturn(List.of(heat));
        when(library.heldAmong(any())).thenReturn(Set.of());
        when(shortLinks.follow(any())).thenReturn(Optional.empty());
    }

    private ResultActions request(RequestPostProcessor user, int tmdbId) throws Exception {
        return mvc.perform(post("/api/requests").with(user)
                .contentType(MediaType.APPLICATION_JSON).content("{\"tmdbId\": " + tmdbId + "}"));
    }

    private ResultActions decide(RequestPostProcessor user, String verdict) throws Exception {
        return mvc.perform(put("/api/requests/949/decision").with(user)
                .contentType(MediaType.APPLICATION_JSON).content("{\"verdict\": \"" + verdict + "\"}"));
    }

    private ResultActions view(RequestPostProcessor user) throws Exception {
        return mvc.perform(get("/api/requests").with(user)).andExpect(status().isOk());
    }

    @Test
    void goesFromLinkToRequestToApprovedToAvailable() throws Exception {
        mvc.perform(get("/api/requests/lookup").param("link", "https://letterboxd.com/film/heat-1995/").with(SAM))
                .andExpect(jsonPath("$[0].film.title").value("Heat"))
                .andExpect(jsonPath("$[0].status").isEmpty());
        request(SAM, 949).andExpect(jsonPath("$.outcome").value("REQUESTED"));
        view(SAM).andExpect(jsonPath("$[0].status").value("PENDING")).andExpect(jsonPath("$[0].mine").value(true));

        decide(ADMIN, "APPROVE").andExpect(status().isNoContent());
        view(SAM).andExpect(jsonPath("$[0].status").value("APPROVED"));

        when(library.heldAmong(any())).thenReturn(Set.of(HEAT));
        view(SAM).andExpect(jsonPath("$[0].status").value("AVAILABLE"));
    }

    @Test
    void aSecondPersonJoinsAndOnlyAdminsSeeNames() throws Exception {
        request(SAM, 949);
        request(ALEX, 949).andExpect(jsonPath("$.outcome").value("JOINED"));
        view(ALEX).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].supporterCount").value(2))
                .andExpect(jsonPath("$[0].supporters").isEmpty());
        view(ADMIN).andExpect(jsonPath("$[0].supporters", contains("sam", "alex")))
                .andExpect(jsonPath("$[0].mine").value(false));
    }

    @Test
    void askingAtTheSameMomentLosesNobody() throws Exception {
        List<Callable<RequestFilm.Outcome>> people = IntStream.range(0, 4)
                .<Callable<RequestFilm.Outcome>>mapToObj(n -> () -> requestFilm.request(new Person("p" + n, "P" + n), HEAT))
                .toList();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (var outcome : executor.invokeAll(people)) {
                assertThat(outcome.get()).isNotNull();
            }
        }
        assertThat(queue.find(HEAT).orElseThrow().supporters()).hasSize(4);
    }

    @Test
    void filmsWeAlreadyHaveAreNotRequested() throws Exception {
        when(library.heldAmong(any())).thenReturn(Set.of(HEAT));
        request(SAM, 949).andExpect(jsonPath("$.outcome").value("ALREADY_AVAILABLE"));
        assertThat(queue.all()).isEmpty();
    }

    @Test
    void requestsStillWorkWhileTheLibraryIsDown() throws Exception {
        when(library.heldAmong(any())).thenThrow(new LibraryUnavailableException(new RuntimeException("down")));
        request(SAM, 949).andExpect(status().isOk());
        view(SAM).andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    void peopleWithdrawOnlyTheirOwnRequest() throws Exception {
        request(SAM, 949);
        mvc.perform(delete("/api/requests/949/mine").with(ALEX)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/requests/949/mine").with(SAM)).andExpect(status().isNoContent());
        view(SAM).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void onlyAdminsDecide() throws Exception {
        request(SAM, 949);
        decide(SAM, "APPROVE").andExpect(status().isForbidden());
        decide(ADMIN, "DECLINE").andExpect(status().isNoContent());
        request(ALEX, 949).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("declined")));
    }

    @Test
    void aShortWordThatIsNoLinkIsSearchedAsATitle() throws Exception {
        when(films.search(anyString(), any())).thenReturn(List.of(new Film(HEAT, "Heat", 1995, null)));
        mvc.perform(get("/api/requests/lookup").param("link", "Heat").with(SAM))
                .andExpect(jsonPath("$[0].film.tmdbId").value(949));
    }

    @Test
    void badInputIsExplained() throws Exception {
        mvc.perform(get("/api/requests/lookup").param("link", "https://example.com/x").with(SAM))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(containsString("Letterboxd")));
        mvc.perform(get("/api/requests/lookup").param("link", " ").with(SAM)).andExpect(status().isBadRequest());
        request(SAM, 0).andExpect(status().isBadRequest());
        request(SAM, 123456).andExpect(status().isBadRequest());
        mvc.perform(get("/api/requests")).andExpect(status().isUnauthorized());
    }
}
