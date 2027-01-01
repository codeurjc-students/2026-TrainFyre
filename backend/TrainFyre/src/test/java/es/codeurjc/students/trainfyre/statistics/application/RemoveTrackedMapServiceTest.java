package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RemoveTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RemoveTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.application.service.RemoveTrackedMapService;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RemoveTrackedMapServiceTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final TrackedMap MAP = TrackedMap.of(
            MAP_ID, new DataSource("renfe", "madrid"), ZoneId.of("Europe/Madrid"), List.of(new TrackedLine(1L, "C1", "C1")));

    @Mock
    private TrackedMapPort trackedMapPort;
    private RemoveTrackedMapUseCase removeTrackedMapUseCase;

    @BeforeEach
    void setUp() {
        removeTrackedMapUseCase = new RemoveTrackedMapService(trackedMapPort);
    }

    @Test
    void shouldSaveTheMapAsRemovedWhenItIsKnown() {
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(MAP));

        Void result = removeTrackedMapUseCase.execute(new RemoveTrackedMapCommand(MAP_ID));

        assertThat(result).isNull();
        verify(trackedMapPort).save(MAP.removed());
    }

    @Test
    void shouldDoNothingWhenTheMapIsNotKnown() {
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.empty());

        removeTrackedMapUseCase.execute(new RemoveTrackedMapCommand(MAP_ID));

        verify(trackedMapPort, never()).save(any(TrackedMap.class));
    }
}
