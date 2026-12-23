package voltan.library.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class CatalogueSyncTest {

    private static CatalogueSync last(String source, int count) {
        return new CatalogueSync(source, count, Instant.EPOCH);
    }

    private static CatalogueSnapshot emptyFrom(String source) {
        return new CatalogueSnapshot(source, List.of());
    }

    @Test
    void aServerThatSuddenlyHasNothingIsNotBelieved() {
        assertThatThrownBy(() -> last("jellyfin", 2).ensureCanBeReplacedBy(emptyFrom("jellyfin")))
                .isInstanceOf(SuspiciousCatalogueException.class);
    }

    @Test
    void emptyIsFineForANewServerOrOneThatWasAlreadyEmpty() {
        assertThatCode(() -> last("sample", 7).ensureCanBeReplacedBy(emptyFrom("jellyfin"))).doesNotThrowAnyException();
        assertThatCode(() -> last("jellyfin", 0).ensureCanBeReplacedBy(emptyFrom("jellyfin"))).doesNotThrowAnyException();
    }
}
