package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.ClearLineGeometryUseCase;
import es.codeurjc.students.trainfyre.network.domain.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearLineGeometryCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static es.codeurjc.students.trainfyre.network.application.service.LineRefFixtures.EXTERNAL_ID;
import static es.codeurjc.students.trainfyre.network.application.service.LineRefFixtures.LINE_BY_ID;
import static es.codeurjc.students.trainfyre.network.application.service.LineRefFixtures.LINE_ID;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.BY_SOURCE;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.SOURCE;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.givenLookupFails;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.givenMapFound;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.givenNoMapFound;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.verifyLookedUp;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ClearLineGeometryServiceTest {

    private static final String MAP_REFS =
            "es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures#mapRefs";
    private static final String LINE_REFS =
            "es.codeurjc.students.trainfyre.network.application.service.LineRefFixtures#";
    private static final MapMetadata METADATA = new MapMetadata(
            SOURCE, "Cercanias Madrid", ZoneId.of("Europe/Madrid"), null, null);
    private static final LineName NAME = new LineName("C1", "Cercanias C1");
    private static final LineType TYPE = LineType.RAIL;
    private static final LineColors COLORS = new LineColors(new HexColor("FF0000"), new HexColor("FFFFFF"));
    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.0, -3.0), new GeoPoint(40.1, -3.1)))));
    private static final LineId OTHER_LINE_ID = new LineId(8L);
    private static final String OTHER_EXTERNAL_ID = "C-2";
    private static final Instant CREATED_AT = Instant.parse("2025-12-31T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private TransportMapPort transportMapPort;
    private ClearLineGeometryUseCase clearLineGeometryUseCase;
    private TransportMap existingMap;

    @BeforeEach
    void setUp() {
        clearLineGeometryUseCase = new ClearLineGeometryService(
                transportMapPort, new MapResolver(transportMapPort, new MapSourcePolicy(transportMapPort)));
        existingMap = TransportMap.reconstitute(MapId.generate(), 0L, METADATA, CREATED_AT, List.of(
                Line.reconstitute(LINE_ID, EXTERNAL_ID, new LineData(NAME, TYPE, COLORS, GEOMETRY, null)),
                Line.reconstitute(OTHER_LINE_ID, OTHER_EXTERNAL_ID, new LineData(NAME, TYPE, COLORS, GEOMETRY, null))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(LINE_REFS + "mapAndLineRefs")
    void shouldRemoveTheGeometryOfTheLineFoundByTheRefAndSaveTheMapWhenCommandIsValid(
            String scenario, MapRef mapRef, LineRef lineRef) {
        givenMapFound(transportMapPort, mapRef, existingMap);

        Void result = clearLineGeometryUseCase.execute(new ClearLineGeometryCommand(mapRef, lineRef, NOW));

        TransportMap savedMap = captureSavedMap();
        assertThat(result).isNull();
        assertThat(savedMap).isSameAs(existingMap);
        assertThat(savedMap.findLine(LINE_ID).getGeometry()).isNull();
        assertThat(savedMap.findLine(LINE_ID).getName()).isEqualTo(NAME);
        assertThat(savedMap.findLine(OTHER_LINE_ID).getGeometry()).isEqualTo(GEOMETRY);
        assertThat(savedMap.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldThrowMapNotFoundExceptionWithoutSavingWhenNoMapMatchesTheRef(String scenario, MapRef mapRef) {
        givenNoMapFound(transportMapPort, mapRef);

        assertThatThrownBy(() -> clearLineGeometryUseCase.execute(commandWith(mapRef, LINE_BY_ID, NOW)))
                .isInstanceOf(MapNotFoundException.class);
        verify(transportMapPort, never()).save(any(TransportMap.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldPropagateExceptionWithoutSavingWhenTheMapLookupFails(String scenario, MapRef mapRef) {
        RuntimeException lookupFailure = new RuntimeException("Could not look up transport map");
        givenLookupFails(transportMapPort, mapRef, lookupFailure);

        assertThatThrownBy(() -> clearLineGeometryUseCase.execute(commandWith(mapRef, LINE_BY_ID, NOW)))
                .isSameAs(lookupFailure);
        verify(transportMapPort, never()).save(any(TransportMap.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(LINE_REFS + "unknownLineRefs")
    void shouldThrowLineNotFoundExceptionWithoutSavingWhenTheMapHasNoLineMatchingTheRef(
            String scenario, LineRef lineRef) {
        givenMapFound(transportMapPort, BY_SOURCE, existingMap);

        assertThatThrownBy(() -> clearLineGeometryUseCase.execute(commandWith(BY_SOURCE, lineRef, NOW)))
                .isInstanceOf(LineNotFoundException.class);
        verify(transportMapPort, never()).save(any(TransportMap.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(LINE_REFS + "existingLineRefs")
    void shouldPropagateIllegalArgumentExceptionWithoutSavingWhenNowIsBeforeTheLastUpdate(
            String scenario, LineRef lineRef) {
        givenMapFound(transportMapPort, BY_SOURCE, existingMap);
        Instant beforeLastUpdate = CREATED_AT.minusSeconds(1);

        assertThatThrownBy(() -> clearLineGeometryUseCase.execute(commandWith(BY_SOURCE, lineRef, beforeLastUpdate)))
                .isInstanceOf(IllegalArgumentException.class);
        verify(transportMapPort, never()).save(any(TransportMap.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldPropagateExceptionWhenSavingFails(String scenario, MapRef mapRef) {
        givenMapFound(transportMapPort, mapRef, existingMap);
        RuntimeException persistenceFailure = new RuntimeException("Could not save transport map");
        doThrow(persistenceFailure).when(transportMapPort).save(any(TransportMap.class));

        assertThatThrownBy(() -> clearLineGeometryUseCase.execute(commandWith(mapRef, LINE_BY_ID, NOW)))
                .isSameAs(persistenceFailure);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldFindTheMapBeforeSavingIt(String scenario, MapRef mapRef) {
        givenMapFound(transportMapPort, mapRef, existingMap);

        clearLineGeometryUseCase.execute(commandWith(mapRef, LINE_BY_ID, NOW));

        InOrder inOrder = inOrder(transportMapPort);
        verifyLookedUp(inOrder, transportMapPort, mapRef);
        inOrder.verify(transportMapPort).save(any(TransportMap.class));
    }

    private static ClearLineGeometryCommand commandWith(MapRef mapRef, LineRef lineRef, Instant now) {
        return new ClearLineGeometryCommand(mapRef, lineRef, now);
    }

    private TransportMap captureSavedMap() {
        ArgumentCaptor<TransportMap> captor = ArgumentCaptor.forClass(TransportMap.class);
        verify(transportMapPort).save(captor.capture());
        return captor.getValue();
    }
}
