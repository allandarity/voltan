package voltan.library.scheduler;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import voltan.library.client.MediaServerUnavailableException;
import voltan.library.service.LibrarySyncService;

class LibrarySyncSchedulerTest {

    @Test
    void anOutageWaitsForTheNextRun() {
        LibrarySyncService service = mock();
        when(service.syncUnattended()).thenThrow(new MediaServerUnavailableException("down", null));
        assertThatCode(() -> new LibrarySyncScheduler(service).run()).doesNotThrowAnyException();
        verify(service).syncUnattended();
    }
}
