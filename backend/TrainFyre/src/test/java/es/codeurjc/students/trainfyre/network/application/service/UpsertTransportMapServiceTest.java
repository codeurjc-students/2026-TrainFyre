package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.DuplicateLineException;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.verify;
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

    @Mock
    private TransportMapPort transportMapPort;
    private UpsertTransportMapUseCase upsertTransportMapUseCase;

    @BeforeEach
    void setUp() {
        upsertTransportMapUseCase = new UpsertTransportMapService(transportMapPort);
    }

    private static Line reported(String externalId) {
        return Line.createLine(externalId, NAME, LineType.BUS, COLORS);
    }

    private static TransportMap stored() {
        Line line = Line.reconstitute(new LineId(1L), "027", NAME, LineType.BUS, COLORS);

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
}
