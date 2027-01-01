package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.out.MapChangePublisherPort;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MapChangeAnnouncerTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final DataSource SOURCE = new DataSource("Renfe", "madrid");
    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final LineName NAME = new LineName("C1", "Cercanias C1");
    private static final LineColors COLORS = new LineColors(new HexColor("0178BC"), new HexColor("FFFFFF"));
    private static final TransportMapSynchronized EXPECTED = new TransportMapSynchronized(
            ID, "renfe", "madrid", "Renfe Madrid", ZONE,
            List.of(new SynchronizedLine(1L, "C1", "C1"), new SynchronizedLine(2L, "C2", "Ramal")));

    @Mock
    private TransportMapPort transportMapPort;
    @Mock
    private MapChangePublisherPort mapChangePublisherPort;
    private MapChangeAnnouncer announcer;

    @BeforeEach
    void setUp() {
        announcer = new MapChangeAnnouncer(transportMapPort, mapChangePublisherPort);
    }

    private static TransportMap stored() {
        return TransportMap.reconstitute(new MapId(ID), 3L, new MapMetadata(SOURCE, "Renfe Madrid", ZONE, "ES", null),
                Instant.parse("2026-12-01T10:00:00Z"),
                List.of(Line.reconstitute(new LineId(1L), "C1", new LineData(NAME, LineType.RAIL, COLORS)),
                        Line.reconstitute(new LineId(2L), "C2", new LineData(new LineName(null, "Ramal"), LineType.RAIL, COLORS))));
    }

    @Test
    void shouldPublishTheMapWithItsLineIdsWhenAMapChangesById() {
        when(transportMapPort.findById(ID, TransportMap.class)).thenReturn(stored());

        announcer.announceChangeOf(ID);

        verify(mapChangePublisherPort).publishSynchronized(EXPECTED);
    }

    @Test
    void shouldPublishTheMapWithItsLineIdsWhenAMapChangesBySource() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(stored()));

        announcer.announceChangeOf(SOURCE);

        verify(mapChangePublisherPort).publishSynchronized(EXPECTED);
    }

    @Test
    void shouldThrowMapNotFoundExceptionAndPublishNothingWhenNoMapHasTheSource() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> announcer.announceChangeOf(SOURCE)).isInstanceOf(MapNotFoundException.class);

        verifyNoInteractions(mapChangePublisherPort);
    }

    @Test
    void shouldPublishTheGivenMapWithItsLineIdsWithoutReadingItAgain() {
        announcer.announceChangeOf(stored());

        verify(mapChangePublisherPort).publishSynchronized(EXPECTED);
        verifyNoInteractions(transportMapPort);
    }

    @Test
    void shouldPublishTheRemovalOfTheMap() {
        announcer.announceRemovalOf(ID);

        verify(mapChangePublisherPort).publishRemoved(new TransportMapRemoved(ID));
    }

    @Test
    void shouldThrowNullPointerExceptionAndPublishNothingWhenTheArgumentIsNull() {
        assertThatThrownBy(() -> announcer.announceChangeOf((UUID) null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> announcer.announceChangeOf((DataSource) null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> announcer.announceChangeOf((TransportMap) null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> announcer.announceRemovalOf(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(mapChangePublisherPort);
    }
}
