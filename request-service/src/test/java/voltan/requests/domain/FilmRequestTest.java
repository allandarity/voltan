package voltan.requests.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FilmRequestTest {

    private static final Instant MONDAY = Instant.parse("2026-01-05T10:00:00Z");
    private static final Instant TUESDAY = Instant.parse("2026-01-06T10:00:00Z");

    private final Film heat = new Film(new TmdbId(949), "Heat", 1995, null);
    private final Person sam = new Person("1", "Sam");
    private final Person alex = new Person("2", "Alex");
    private final FilmRequest request = FilmRequest.open(heat, sam, MONDAY);

    @Test
    void laterAskersJoinOnce() {
        request.join(alex, TUESDAY);
        request.join(alex, TUESDAY);
        assertThat(request.supporters()).extracting(Supporter::person).containsExactly(sam, alex);
        assertThat(request.requestedAt()).isEqualTo(MONDAY);
    }

    @Test
    void lastsAsLongAsSomeoneWantsTheFilm() {
        request.join(alex, TUESDAY);
        assertThat(request.leave(sam)).isTrue();
        assertThat(request.leave(alex)).isFalse();
    }

    @Test
    void aDeclinedRequestCannotBeJoinedUntilTheAdminChangesTheirMind() {
        request.decide(Decision.DECLINED);
        assertThatThrownBy(() -> request.join(alex, TUESDAY)).isInstanceOf(RequestDeclinedException.class);
        request.decide(Decision.APPROVED);
        request.join(alex, TUESDAY);
        assertThat(request.isSupportedBy(alex)).isTrue();
    }

    @Test
    void becomesAvailableWhenTheLibraryHasTheFilm() {
        request.decide(Decision.APPROVED);
        assertThat(RequestStatus.of(request, Set.of())).isEqualTo(RequestStatus.APPROVED);
        assertThat(RequestStatus.of(request, Set.of(heat.id()))).isEqualTo(RequestStatus.AVAILABLE);
    }
}
