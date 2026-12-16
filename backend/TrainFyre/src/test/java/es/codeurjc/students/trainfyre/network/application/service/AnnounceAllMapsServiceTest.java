package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.in.AnnounceAllMapsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.AnnounceAllMapsCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnnounceAllMapsServiceTest {

    private static final int SLICE_SIZE = 50;
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    private TransportMapPort transportMapPort;
    @Mock
    private MapChangeAnnouncer mapChangeAnnouncer;
    private AnnounceAllMapsUseCase announceAllMapsUseCase;

    @BeforeEach
    void setUp() {
        announceAllMapsUseCase = new AnnounceAllMapsService(transportMapPort, mapChangeAnnouncer);
    }

    private static TransportMap map(String externalId) {
        return TransportMap.createTransportMap(
                new MapMetadata(new DataSource("renfe", externalId), externalId, ZoneId.of("Europe/Madrid"), "ES", null), NOW);
    }

    @Test
    void shouldAnnounceEveryMapOfEverySliceAndReturnHowManyThereAre() {
        TransportMap first = map("madrid");
        TransportMap second = map("barcelona");
        TransportMap third = map("valencia");
        when(transportMapPort.findSlice(new Pageable(0, SLICE_SIZE))).thenReturn(new SliceResponse<>(List.of(first, second), 0, true));
        when(transportMapPort.findSlice(new Pageable(1, SLICE_SIZE))).thenReturn(new SliceResponse<>(List.of(third), 1, false));

        Integer announced = announceAllMapsUseCase.execute(new AnnounceAllMapsCommand());

        assertThat(announced).isEqualTo(3);
        var order = inOrder(mapChangeAnnouncer);
        order.verify(mapChangeAnnouncer).announceChangeOf(first);
        order.verify(mapChangeAnnouncer).announceChangeOf(second);
        order.verify(mapChangeAnnouncer).announceChangeOf(third);
    }

    @Test
    void shouldAnnounceNothingAndReturnZeroWhenThereAreNoMaps() {
        when(transportMapPort.findSlice(new Pageable(0, SLICE_SIZE))).thenReturn(new SliceResponse<>(List.of(), 0, false));

        Integer announced = announceAllMapsUseCase.execute(new AnnounceAllMapsCommand());

        assertThat(announced).isZero();
        verifyNoInteractions(mapChangeAnnouncer);
    }

    @Test
    void shouldStopAndLetTheFailureReachTheCallerWhenAMapCannotBeAnnounced() {
        TransportMap first = map("madrid");
        TransportMap second = map("barcelona");
        when(transportMapPort.findSlice(new Pageable(0, SLICE_SIZE))).thenReturn(new SliceResponse<>(List.of(first, second), 0, false));
        RuntimeException failure = new RuntimeException("a listener failed");
        doThrow(failure).when(mapChangeAnnouncer).announceChangeOf(first);

        assertThatThrownBy(() -> announceAllMapsUseCase.execute(new AnnounceAllMapsCommand())).isSameAs(failure);

        verify(mapChangeAnnouncer).announceChangeOf(any(TransportMap.class));
    }
}
