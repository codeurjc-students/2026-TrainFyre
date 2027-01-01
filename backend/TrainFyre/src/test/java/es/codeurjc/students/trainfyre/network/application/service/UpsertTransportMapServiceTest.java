package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.StopPort;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.DuplicateLineException;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.LineStops;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import es.codeurjc.students.trainfyre.network.domain.StopSequence;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpsertTransportMapServiceTest {

    private static final DataSource SOURCE = new DataSource("emt-madrid", "madrid");
    private static final MapMetadata METADATA =
            new MapMetadata(SOURCE, "EMT Madrid", ZoneId.of("Europe/Madrid"), "ES", null);
    private static final MapMetadata NEW_METADATA =
            new MapMetadata(SOURCE, "EMT Madrid bus", ZoneId.of("Europe/Madrid"), "ES", null);
    private static final Instant STORED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final LineName NAME = new LineName("27", "Embajadores - Castilla");
    private static final LineColors COLORS = new LineColors(new HexColor("0178BC"), new HexColor("FFFFFF"));
    private static final MapId MAP_ID = new MapId(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.0, -3.0), new GeoPoint(40.1, -3.1)))));

    @Mock
    private TransportMapPort transportMapPort;
    @Mock
    private StopPort stopPort;
    @Mock
    private MapChangeAnnouncer mapChangeAnnouncer;
    private UpsertTransportMapUseCase upsertTransportMapUseCase;

    @BeforeEach
    void setUp() {
        upsertTransportMapUseCase = new UpsertTransportMapService(transportMapPort, stopPort, mapChangeAnnouncer);
    }

    private static Line reported(String externalId) {
        return Line.createLine(externalId, NAME, LineType.BUS, COLORS);
    }

    private static TransportMap stored() {
        Line line = Line.reconstitute(new LineId(1L), "027", new LineData(NAME, LineType.BUS, COLORS));

        return TransportMap.reconstitute(MAP_ID, 4L, METADATA, STORED_AT, List.of(line));
    }

    private static UpsertTransportMapCommand command(MapMetadata metadata, String... lineExternalIds) {
        return new UpsertTransportMapCommand(metadata, Arrays.stream(lineExternalIds).map(UpsertTransportMapServiceTest::reported).toList(), NOW);
    }

    private TransportMap savedMap() {
        ArgumentCaptor<TransportMap> captor = ArgumentCaptor.forClass(TransportMap.class);
        verify(transportMapPort).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void shouldCreateTheMapWithItsLinesAndReturnCreatedWhenNoMapHasTheSource() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty());

        UpsertResult result = upsertTransportMapUseCase.execute(command(METADATA, "027", "044"));

        TransportMap created = savedMap();
        assertThat(result).isEqualTo(UpsertResult.CREATED);
        assertThat(created.getMapMetadata()).isEqualTo(METADATA);
        assertThat(created.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(created.linesByExternalId()).extracting(Line::getExternalId).containsExactlyInAnyOrder("027", "044");
    }

    @Test
    void shouldReturnUnchangedWithoutSavingWhenTheMapAlreadyMatchesTheReport() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(stored()));

        UpsertResult result = upsertTransportMapUseCase.execute(command(METADATA, "027"));

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(transportMapPort, never()).save(any());
    }

    @Test
    void shouldUpdateTheStoredMapAndReturnUpdatedWhenTheReportDiffers() {
        TransportMap stored = stored();
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(stored));

        UpsertResult result = upsertTransportMapUseCase.execute(command(NEW_METADATA, "027", "044"));

        TransportMap saved = savedMap();
        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        assertThat(saved).isSameAs(stored);
        assertThat(saved.getMapMetadata()).isEqualTo(NEW_METADATA);
        assertThat(saved.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(saved.findLine("027").getId()).isEqualTo(new LineId(1L));
        assertThat(saved.findLine("044").getId()).isNull();
    }

    @Test
    void shouldCreateTheMapWithTheReportedBoundsAndLineGeometries() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty());
        UpsertTransportMapCommand command = new UpsertTransportMapCommand(
                METADATA, BOUNDS, List.of(Line.createLine("027", new LineData(NAME, LineType.BUS, COLORS, GEOMETRY, null))), NOW);

        UpsertResult result = upsertTransportMapUseCase.execute(command);

        TransportMap created = savedMap();
        assertThat(result).isEqualTo(UpsertResult.CREATED);
        assertThat(created.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(created.findLine("027").getGeometry()).isEqualTo(GEOMETRY);
    }

    @Test
    void shouldUpdateTheMapAndReturnUpdatedWhenOnlyTheReportedBoundsDiffer() {
        TransportMap stored = stored();
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(stored));

        UpsertResult result = upsertTransportMapUseCase.execute(
                new UpsertTransportMapCommand(METADATA, BOUNDS, List.of(reported("027")), NOW));

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        assertThat(savedMap().getMapBounds()).isEqualTo(BOUNDS);
    }

    @Test
    void shouldUpdateTheLineAndReturnUpdatedWhenOnlyTheReportedGeometryDiffers() {
        TransportMap stored = stored();
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(stored));

        UpsertResult result = upsertTransportMapUseCase.execute(new UpsertTransportMapCommand(
                METADATA, null, List.of(Line.createLine("027", new LineData(NAME, LineType.BUS, COLORS, GEOMETRY, null))), NOW));

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        assertThat(savedMap().findLine("027").getGeometry()).isEqualTo(GEOMETRY);
        assertThat(savedMap().findLine("027").getId()).isEqualTo(new LineId(1L));
    }

    @Test
    void shouldReturnUnchangedWithoutSavingWhenBoundsAndGeometriesAreTheStoredOnes() {
        Line line = Line.reconstitute(new LineId(1L), "027", new LineData(NAME, LineType.BUS, COLORS, GEOMETRY, null));
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(
                TransportMap.reconstitute(MAP_ID, 4L, METADATA, BOUNDS, STORED_AT, List.of(line))));

        UpsertResult result = upsertTransportMapUseCase.execute(new UpsertTransportMapCommand(
                METADATA, BOUNDS, List.of(Line.createLine("027", new LineData(NAME, LineType.BUS, COLORS, GEOMETRY, null))), NOW));

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(transportMapPort, never()).save(any());
    }

    @Test
    void shouldKeepTheStoredBoundsAndGeometryWhenTheReportHasNone() {
        Line line = Line.reconstitute(new LineId(1L), "027", new LineData(NAME, LineType.BUS, COLORS, GEOMETRY, null));
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(
                TransportMap.reconstitute(MAP_ID, 4L, METADATA, BOUNDS, STORED_AT, List.of(line))));

        UpsertResult result = upsertTransportMapUseCase.execute(command(NEW_METADATA, "027"));

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        assertThat(savedMap().getMapBounds()).isEqualTo(BOUNDS);
        assertThat(savedMap().findLine("027").getGeometry()).isEqualTo(GEOMETRY);
    }

    @Test
    void shouldKeepTheLinesTheReportDoesNotMentionWhenItUpdatesTheMap() {
        TransportMap stored = stored();
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(stored));

        upsertTransportMapUseCase.execute(command(NEW_METADATA, "044"));

        assertThat(savedMap().linesByExternalId()).extracting(Line::getExternalId).containsExactlyInAnyOrder("027", "044");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("conflictsOfAnotherReport")
    void shouldReadTheMapAgainAndApplyTheReportOnceMoreWhenAnotherReportWritesItAtTheSameTime(String scenario, RuntimeException conflict) {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty()).thenReturn(Optional.of(stored()));
        doThrow(conflict).doNothing().when(transportMapPort).save(any());

        UpsertResult result = upsertTransportMapUseCase.execute(command(NEW_METADATA, "027"));

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        verify(transportMapPort, times(2)).findBySource(SOURCE);
        verify(transportMapPort, times(2)).save(any());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("conflictsOfAnotherReport")
    void shouldGiveUpAndThrowTheConflictWhenItHappensAgainAfterTheRetry(String scenario, RuntimeException conflict) {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty());
        doThrow(conflict).when(transportMapPort).save(any());

        assertThatThrownBy(() -> upsertTransportMapUseCase.execute(command(METADATA, "027"))).isSameAs(conflict);

        verify(transportMapPort, times(2)).save(any());
    }

    @Test
    void shouldNotRetryNorSwallowOtherFailuresOfTheSave() {
        IllegalStateException failure = new IllegalStateException("the database is down");
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty());
        doThrow(failure).when(transportMapPort).save(any());

        assertThatThrownBy(() -> upsertTransportMapUseCase.execute(command(METADATA, "027"))).isSameAs(failure);

        verify(transportMapPort, times(1)).save(any());
    }

    @Test
    void shouldPropagateTheFailureOfTheLookupWithoutSaving() {
        IllegalStateException failure = new IllegalStateException("the database is down");
        when(transportMapPort.findBySource(SOURCE)).thenThrow(failure);

        assertThatThrownBy(() -> upsertTransportMapUseCase.execute(command(METADATA, "027"))).isSameAs(failure);

        verify(transportMapPort, never()).save(any());
    }

    @Test
    void shouldThrowOutdatedUpdateExceptionWithoutSavingWhenTheCommandIsOlderThanTheLastUpdate() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(stored()));
        UpsertTransportMapCommand old = new UpsertTransportMapCommand(NEW_METADATA, List.of(), STORED_AT.minusSeconds(1));

        assertThatThrownBy(() -> upsertTransportMapUseCase.execute(old)).isInstanceOf(OutdatedUpdateException.class);

        verify(transportMapPort, never()).save(any());
    }

    @Test
    void shouldThrowDuplicateLineExceptionWithoutSavingWhenTwoReportedLinesShareTheExternalId() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> upsertTransportMapUseCase.execute(command(METADATA, "027", "027")))
                .isInstanceOf(DuplicateLineException.class);

        verify(transportMapPort, never()).save(any());
    }

    private static Stream<Arguments> conflictsOfAnotherReport() {
        return Stream.of(
                Arguments.of("the map was created by another report", new MapAlreadyExistsException("already exists")),
                Arguments.of("the map was changed by another report", new ConcurrentMapUpdateException("changed")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("announcedResults")
    void shouldAnnounceTheChangeOfTheMapWhateverTheResult(String scenario, UpsertResult expected, MapMetadata metadata, boolean stored) {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(stored ? Optional.of(stored()) : Optional.empty());

        UpsertResult result = upsertTransportMapUseCase.execute(command(metadata, "027"));

        assertThat(result).isEqualTo(expected);
        verify(mapChangeAnnouncer).announceChangeOf(SOURCE);
    }

    static Stream<Arguments> announcedResults() {
        return Stream.of(
                Arguments.of("created", UpsertResult.CREATED, METADATA, false),
                Arguments.of("updated", UpsertResult.UPDATED, NEW_METADATA, true),
                Arguments.of("unchanged", UpsertResult.UNCHANGED, METADATA, true));
    }

    @Test
    void shouldNotAnnounceAnythingWhenSavingFails() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty());
        doThrow(new RuntimeException("Could not save transport map")).when(transportMapPort).save(any(TransportMap.class));

        assertThatThrownBy(() -> upsertTransportMapUseCase.execute(command(METADATA, "027"))).isInstanceOf(RuntimeException.class);

        verifyNoInteractions(mapChangeAnnouncer);
    }

    private static final LineStops LINE_STOPS = new LineStops(List.of(new StopSequence(null, List.of("A", "B"))), List.of("A", "B"));

    private static UpsertTransportMapCommand commandWithStops(Stop... stops) {
        return new UpsertTransportMapCommand(
                METADATA, null, List.of(Line.createLine("027", new LineData(NAME, LineType.BUS, COLORS, null, LINE_STOPS))), List.of(stops), NOW);
    }

    private static TransportMap storedWithStops() {
        Line line = Line.reconstitute(new LineId(1L), "027", new LineData(NAME, LineType.BUS, COLORS, null, LINE_STOPS));
        return TransportMap.reconstitute(MAP_ID, 4L, METADATA, STORED_AT, List.of(line));
    }

    private static Stop stop(String externalId, String name) {
        return new Stop(externalId, null, name, new GeoPoint(40.0, -3.0));
    }

    @Test
    void shouldSaveTheStopsOfTheMapAfterCreatingIt() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.empty());

        upsertTransportMapUseCase.execute(commandWithStops(stop("A", "Alfa"), stop("B", "Bravo"), stop("C", "Where no line stops")));

        MapId created = savedMap().getId();
        InOrder inOrder = inOrder(transportMapPort, stopPort);
        inOrder.verify(transportMapPort).save(any());
        inOrder.verify(stopPort).replaceAllOf(created, List.of(stop("A", "Alfa"), stop("B", "Bravo")));
    }

    @Test
    void shouldReplaceTheStopsAndReturnUpdatedWhenOnlyTheyDiffer() {
        when(transportMapPort.findBySource(SOURCE)).thenReturn(Optional.of(storedWithStops()));
        when(stopPort.findAllOf(MAP_ID)).thenReturn(List.of(stop("A", "Alfa"), stop("B", "Old name")));

        UpsertResult result = upsertTransportMapUseCase.execute(commandWithStops(stop("A", "Alfa"), stop("B", "Bravo")));

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        verify(transportMapPort, never()).save(any());
        verify(stopPort).replaceAllOf(MAP_ID, List.of(stop("A", "Alfa"), stop("B", "Bravo")));
    }

    @Test
    void shouldNotTouchTheStopsWhenTheyAreTheSameOrTheReportHasNone() {
        when(transportMapPort.findBySource(SOURCE)).thenAnswer(call -> Optional.of(storedWithStops()));
        when(stopPort.findAllOf(MAP_ID)).thenReturn(List.of(stop("B", "Bravo"), stop("A", "Alfa")));

        assertThat(upsertTransportMapUseCase.execute(commandWithStops(stop("A", "Alfa"), stop("B", "Bravo")))).isEqualTo(UpsertResult.UNCHANGED);
        assertThat(upsertTransportMapUseCase.execute(command(METADATA, "027"))).isEqualTo(UpsertResult.UNCHANGED);
        verify(stopPort, never()).replaceAllOf(any(), any());
    }
}
