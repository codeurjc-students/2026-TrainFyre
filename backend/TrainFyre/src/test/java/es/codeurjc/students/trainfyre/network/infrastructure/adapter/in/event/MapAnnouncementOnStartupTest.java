package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.network.application.port.in.AnnounceAllMapsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.AnnounceAllMapsCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MapAnnouncementOnStartupTest {

    @Mock
    private AnnounceAllMapsUseCase announceAllMapsUseCase;
    private MapAnnouncementOnStartup onStartup;

    @BeforeEach
    void setUp() {
        onStartup = new MapAnnouncementOnStartup(announceAllMapsUseCase);
    }

    @Test
    void shouldAnnounceEveryStoredMapWhenTheApplicationIsReady() {
        when(announceAllMapsUseCase.execute(new AnnounceAllMapsCommand())).thenReturn(3);

        onStartup.onApplicationReady();

        verify(announceAllMapsUseCase).execute(new AnnounceAllMapsCommand());
    }

    @Test
    void shouldNotStopTheApplicationFromStartingWhenAnnouncingFails() {
        when(announceAllMapsUseCase.execute(new AnnounceAllMapsCommand())).thenThrow(new IllegalStateException("a listener failed"));

        assertThatCode(onStartup::onApplicationReady).doesNotThrowAnyException();
    }
}
