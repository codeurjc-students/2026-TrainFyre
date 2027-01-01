package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RemoveTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.SynchronizeTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RemoveTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeTrackedMapCommand;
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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TransportMapChangeListenerTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");

    @Mock
    private SynchronizeTrackedMapUseCase synchronizeTrackedMapUseCase;
    @Mock
    private RemoveTrackedMapUseCase removeTrackedMapUseCase;
    private TransportMapChangeListener listener;

    @BeforeEach
    void setUp() {
        listener = new TransportMapChangeListener(synchronizeTrackedMapUseCase, removeTrackedMapUseCase);
    }

    @Test
    void shouldSynchronizeTheTrackedMapWithTheMapAndTheLinesOfTheEvent() {
        listener.onTransportMapSynchronized(new TransportMapSynchronized(
                MAP_ID, "renfe", "madrid", "Madrid", ZONE, List.of(new SynchronizedLine(1L, "C1", "C1"), new SynchronizedLine(2L, "C2", "Ramal"))));

        verify(synchronizeTrackedMapUseCase).execute(new SynchronizeTrackedMapCommand(TrackedMap.of(
                MAP_ID, new DataSource("renfe", "madrid"), ZONE, List.of(new TrackedLine(1L, "C1", "C1"), new TrackedLine(2L, "C2", "Ramal")))));
    }

    @Test
    void shouldSynchronizeAMapWithoutLines() {
        listener.onTransportMapSynchronized(new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE, List.of()));

        verify(synchronizeTrackedMapUseCase).execute(new SynchronizeTrackedMapCommand(
                TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), ZONE, List.of())));
    }

    @Test
    void shouldRemoveTheTrackedMapOfTheEvent() {
        listener.onTransportMapRemoved(new TransportMapRemoved(MAP_ID));

        verify(removeTrackedMapUseCase).execute(new RemoveTrackedMapCommand(MAP_ID));
    }

    @Test
    void shouldLetAFailureOfTheUseCasesReachThePublisher() {
        RuntimeException failure = new RuntimeException("Could not save the map");
        doThrow(failure).when(synchronizeTrackedMapUseCase).execute(any(SynchronizeTrackedMapCommand.class));
        doThrow(failure).when(removeTrackedMapUseCase).execute(any(RemoveTrackedMapCommand.class));

        assertThatThrownBy(() -> listener.onTransportMapSynchronized(new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE, List.of())))
                .isSameAs(failure);
        assertThatThrownBy(() -> listener.onTransportMapRemoved(new TransportMapRemoved(MAP_ID))).isSameAs(failure);
    }
}
