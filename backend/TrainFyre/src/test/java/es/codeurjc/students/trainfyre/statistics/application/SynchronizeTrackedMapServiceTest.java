package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.in.SynchronizeTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.application.service.SynchronizeTrackedMapService;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SynchronizeTrackedMapServiceTest {

    private static final TrackedMap MAP = TrackedMap.of(
            UUID.fromString("00000000-0000-0000-0000-000000000001"), new DataSource("renfe", "madrid"), ZoneId.of("Europe/Madrid"),
            List.of(new TrackedLine(1L, "C1", "C1")));

    @Mock
    private TrackedMapPort trackedMapPort;
    private SynchronizeTrackedMapUseCase synchronizeTrackedMapUseCase;

    @BeforeEach
    void setUp() {
        synchronizeTrackedMapUseCase = new SynchronizeTrackedMapService(trackedMapPort);
    }

    @Test
    void shouldSaveTheMapOfTheCommand() {
        Void result = synchronizeTrackedMapUseCase.execute(new SynchronizeTrackedMapCommand(MAP));

        assertThat(result).isNull();
        verify(trackedMapPort).save(MAP);
    }

    @Test
    void shouldLetAFailureOfThePortReachTheCaller() {
        RuntimeException failure = new RuntimeException("Could not save the map");
        doThrow(failure).when(trackedMapPort).save(any(TrackedMap.class));

        assertThatThrownBy(() -> synchronizeTrackedMapUseCase.execute(new SynchronizeTrackedMapCommand(MAP))).isSameAs(failure);
    }
}
