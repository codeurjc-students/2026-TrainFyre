package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.network.application.port.in.DeleteTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.DeleteTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The network module and the statistics module are only joined by events. This test uses the real services, the real
 * publisher and the real listener of both, and replaces only their ports.
 */
@SpringBootTest
class TransportMapSynchronizationIntegrationTest {

    private static final UUID MAP_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final DataSource SOURCE = new DataSource("renfe", "madrid");
    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final MapMetadata METADATA = new MapMetadata(SOURCE, "Renfe Madrid", ZONE, "ES", null);
    private static final LineName NAME = new LineName("C1", "Cercanias C1");
    private static final LineColors COLORS = new LineColors(new HexColor("0178BC"), new HexColor("FFFFFF"));
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired
    private UpsertTransportMapUseCase upsertTransportMapUseCase;
    @Autowired
    private DeleteTransportMapUseCase deleteTransportMapUseCase;

    @MockitoBean
    private TransportMapPort transportMapPort;
    @MockitoBean
    private TrackedMapPort trackedMapPort;

    private TransportMap stored() {
        return TransportMap.reconstitute(new MapId(MAP_ID), 0L, METADATA, NOW,
                List.of(Line.reconstitute(new LineId(7L), "C1", new LineData(NAME, LineType.RAIL, COLORS))));
    }

    @Test
    void shouldTrackTheMapWithItsInternalIdsWhenTheNetworkUpsertsIt() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty(), Optional.of(stored()));

        upsertTransportMapUseCase.execute(new UpsertTransportMapCommand(
                METADATA, List.of(Line.createLine("C1", NAME, LineType.RAIL, COLORS)), NOW));

        verify(trackedMapPort).save(TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), ZONE, List.of(new TrackedLine(7L, "C1", "C1"))));
    }

    @Test
    void shouldTrackTheMapAsRemovedWhenTheNetworkDeletesIt() {
        TransportMap map = stored();
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(map));
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(
                TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), ZONE, List.of(new TrackedLine(7L, "C1", "C1")))));

        deleteTransportMapUseCase.execute(new DeleteTransportMapCommand(new MapRef.BySource(SOURCE)));

        verify(trackedMapPort).save(TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), ZONE, List.of()).removed());
    }
}
