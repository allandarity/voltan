package voltan.library.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import voltan.library.client.MediaServerCatalogue;
import voltan.library.client.MediaServerClient;
import voltan.library.entity.LibrarySync;
import voltan.library.repository.LibrarySyncRepository;
import voltan.library.repository.MovieRepository;

class LibrarySyncServiceTest {

    private final MediaServerClient mediaServer = mock();
    private final MovieRepository movies = mock();
    private final LibrarySyncRepository syncs = mock();
    private final LibrarySyncService service = new LibrarySyncService(
            mediaServer, movies, syncs, new TransactionTemplate(mock(PlatformTransactionManager.class)));

    private void lastSyncWas(String source, int count) {
        when(syncs.findLatest()).thenReturn(Optional.of(new LibrarySync(source, count, Instant.EPOCH)));
        when(syncs.save(any())).thenAnswer(call -> call.getArgument(0));
        when(mediaServer.fetchCatalogue()).thenReturn(new MediaServerCatalogue("jellyfin", List.of()));
    }

    @Test
    void aServerThatSuddenlyHasNothingIsNotBelieved() {
        lastSyncWas("jellyfin", 2);
        assertThatThrownBy(service::sync).isInstanceOf(SuspiciousCatalogueException.class);
        verifyNoInteractions(movies);
    }

    @Test
    void emptyIsFineForANewServerOrOneThatWasAlreadyEmpty() {
        lastSyncWas("sample", 7);
        assertThat(service.sync().getMovieCount()).isZero();
        lastSyncWas("jellyfin", 0);
        assertThat(service.sync().getMovieCount()).isZero();
    }
}
