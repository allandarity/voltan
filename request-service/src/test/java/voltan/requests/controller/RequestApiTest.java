package voltan.requests.controller;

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
import voltan.common.film.Film;
import voltan.common.film.FilmClient;
import voltan.common.film.FilmClientException;
import voltan.common.film.UnknownFilmException;
import voltan.common.library.LibraryClient;
import voltan.common.library.LibraryUnavailableException;
import voltan.common.security.CurrentUser;
import voltan.requests.client.LetterboxdShortLinkClient;
import voltan.requests.dto.RequestOutcomeResponse;
import voltan.requests.repository.FilmRequestRepository;
import voltan.requests.service.RequestService;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class RequestApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    private static final int HEAT = 949;
    private static final RequestPostProcessor SAM = user("sam");
    private static final RequestPostProcessor ALEX = user("alex");
    private static final RequestPostProcessor ADMIN = jwt()
            .jwt(token -> token.subject("boss").claim("name", "boss"))
            .authorities(new SimpleGrantedAuthority("ROLE_admin"));

    @Autowired
    MockMvc mvc;
    @Autowired
    FilmRequestRepository requests;
    @Autowired
    RequestService requestService;
    @MockitoBean
    FilmClient films;
    @MockitoBean
    LibraryClient library;
    @MockitoBean
    LetterboxdShortLinkClient shortLinks;

    private static RequestPostProcessor user(String name) {
        return jwt().jwt(token -> token.subject(name).claim("name", name));
    }

    @BeforeEach
    void anEmptyQueueAndNothingInTheLibrary() {
        requests.deleteAll();
        var heat = new Film(HEAT, "Heat", "Heat", 1995, "/heat.jpg", 7000);
        when(films.get(HEAT)).thenReturn(heat);
        when(films.get(123456)).thenThrow(new UnknownFilmException(123456));
        when(films.search("heat", 1995)).thenReturn(List.of(heat));
        when(library.availableAmong(any())).thenReturn(Set.of());
        when(shortLinks.findTarget(any())).thenReturn(Optional.empty());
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

        when(library.availableAmong(any())).thenReturn(Set.of(HEAT));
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
        List<Callable<RequestOutcomeResponse>> people = IntStream.range(0, 4)
                .<Callable<RequestOutcomeResponse>>mapToObj(n -> () -> requestService.requestFilm(
                        new CurrentUser("p" + n, "P" + n, false), HEAT))
                .toList();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (var outcome : executor.invokeAll(people)) {
                assertThat(outcome.get()).isNotNull();
            }
        }
        assertThat(requests.findById(HEAT).orElseThrow().supporters()).hasSize(4);
    }

    @Test
    void filmsWeAlreadyHaveAreNotRequested() throws Exception {
        when(library.availableAmong(any())).thenReturn(Set.of(HEAT));
        request(SAM, 949).andExpect(jsonPath("$.outcome").value("ALREADY_AVAILABLE"));
        assertThat(requests.findAll()).isEmpty();
    }

    @Test
    void requestsStillWorkWhileTheLibraryIsDown() throws Exception {
        when(library.availableAmong(any())).thenThrow(new LibraryUnavailableException(new RuntimeException("down")));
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
    void withdrawingAndAskingAgainDoesNotUndoADecline() throws Exception {
        request(SAM, 949);
        decide(ADMIN, "DECLINE");
        mvc.perform(delete("/api/requests/949/mine").with(SAM)).andExpect(status().isConflict());
        request(SAM, 949).andExpect(status().isConflict());
        view(SAM).andExpect(jsonPath("$[0].status").value("DECLINED"));
    }

    @Test
    void aShortWordThatIsNoLinkIsSearchedAsATitle() throws Exception {
        when(films.search(anyString(), any())).thenReturn(List.of(new Film(HEAT, "Heat", "Heat", 1995, null, 7000)));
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

    @Test
    void aShortLinkIsFollowedToItsFilm() throws Exception {
        when(shortLinks.findTarget("dGNE")).thenReturn(Optional.of("https://letterboxd.com/film/heat-1995/"));
        mvc.perform(get("/api/requests/lookup").param("link", "https://boxd.it/dGNE").with(SAM))
                .andExpect(jsonPath("$[0].film.tmdbId").value(949));
    }

    @Test
    void aShortLinkToSomethingElseIsSearchedAsATitle() throws Exception {
        when(shortLinks.findTarget("Heat")).thenReturn(Optional.of("https://letterboxd.com/sam/list/best/"));
        when(films.search("Heat", null)).thenReturn(List.of(new Film(HEAT, "Heat", "Heat", 1995, null, 7000)));
        mvc.perform(get("/api/requests/lookup").param("link", "Heat").with(SAM))
                .andExpect(jsonPath("$[0].film.tmdbId").value(949));
    }

    @Test
    void lookingUpShowsWhereARequestStands() throws Exception {
        request(SAM, 949);
        decide(ADMIN, "DECLINE");
        var lookup = get("/api/requests/lookup").param("link", "heat-1995").with(ALEX);
        mvc.perform(lookup).andExpect(jsonPath("$[0].status").value("DECLINED"));
        requests.deleteAll();
        when(library.availableAmong(any())).thenReturn(Set.of(HEAT));
        mvc.perform(lookup).andExpect(jsonPath("$[0].status").value("AVAILABLE"));
    }

    @Test
    void leavingARequestOthersAlsoMadeKeepsIt() throws Exception {
        request(SAM, 949);
        request(ALEX, 949);
        mvc.perform(delete("/api/requests/949/mine").with(SAM)).andExpect(status().isNoContent());
        view(ALEX).andExpect(jsonPath("$[0].supporterCount").value(1)).andExpect(jsonPath("$[0].mine").value(true));
    }

    @Test
    void undecidedRequestsComeFirstAndThenTheLongestWaiting() throws Exception {
        when(films.get(1)).thenReturn(new Film(1, "First", null, null, null, 0));
        when(films.get(2)).thenReturn(new Film(2, "Second", null, null, null, 0));
        request(SAM, 949);
        request(SAM, 1);
        request(SAM, 2);
        decide(ADMIN, "APPROVE");
        view(SAM).andExpect(jsonPath("$[*].film.title", contains("First", "Second", "Heat")));
    }

    @Test
    void aFilmDatabaseOutageIsExplained() throws Exception {
        when(films.search(anyString(), any())).thenThrow(new FilmClientException("http://10.0.0.1 refused", null));
        mvc.perform(get("/api/requests/lookup").param("link", "Lady Bird").with(SAM)).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("Film search isn't working right now."));
    }

    @Test
    void onlyExistingRequestsCanBeDecided() throws Exception {
        decide(ADMIN, "APPROVE").andExpect(status().isNotFound());
        decide(ADMIN, "MAYBE").andExpect(status().isBadRequest());
    }

    @Test
    void aTitleWinsFromTheShortLinkWithTheSameName() throws Exception {
        when(films.search("Tenet", null)).thenReturn(List.of(new Film(577922, "Tenet", "Tenet", 2020, null, 9000)));
        when(shortLinks.findTarget("Tenet")).thenReturn(Optional.of("https://letterboxd.com/film/horrible-bosses-2/"));
        mvc.perform(get("/api/requests/lookup").param("link", "Tenet").with(SAM))
                .andExpect(jsonPath("$[0].film.title").value("Tenet"));
    }

    @Test
    void filmsWithExactlyThatTitleComeFirst() throws Exception {
        when(films.search("Drive", null)).thenReturn(List.of(new Film(1, "Sex Drive", null, 2008, null, 1000),
                new Film(2, "Drive", null, 1997, null, 200), new Film(3, "Drive", null, 2011, null, 13000)));
        mvc.perform(get("/api/requests/lookup").param("link", "Drive").with(SAM))
                .andExpect(jsonPath("$[*].film.tmdbId", contains(3, 2, 1)));
    }

    @Test
    void aBareCodeStillWorks() throws Exception {
        when(films.search("dGNE", null)).thenReturn(List.of(new Film(1, "Something dGNE", null, 2000, null, 1)));
        when(shortLinks.findTarget("dGNE")).thenReturn(Optional.of("https://letterboxd.com/film/heat-1995/"));
        mvc.perform(get("/api/requests/lookup").param("link", "dGNE").with(SAM))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].film.tmdbId").value(949));
    }
}
