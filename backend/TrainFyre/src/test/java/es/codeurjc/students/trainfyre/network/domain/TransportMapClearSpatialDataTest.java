package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransportMapClearSpatialDataTest {

    private static final MapMetadata METADATA = new MapMetadata(new DataSource("metro-madrid", "madrid"), "Metro de Madrid", ZoneId.of("Europe/Madrid"), null, null);
    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.0, -3.0), new GeoPoint(40.1, -3.1)))));
    private static final LineName NAME = new LineName("L1", "Line 1");
    private static final LineId WITH_GEOMETRY_ID = new LineId(1L);
    private static final LineId WITHOUT_GEOMETRY_ID = new LineId(2L);
    private static final Instant STORED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    private static TransportMap map(MapBounds bounds) {
        Line withGeometry = Line.reconstitute(WITH_GEOMETRY_ID, "L1", NAME, LineType.METRO, LineColors.defaultFor("L1"), GEOMETRY);
        Line withoutGeometry = Line.reconstitute(WITHOUT_GEOMETRY_ID, "L2", NAME, LineType.METRO, LineColors.defaultFor("L2"));

        return TransportMap.reconstitute(new MapId(UUID.randomUUID()), 3L, METADATA, bounds, STORED_AT, List.of(withGeometry, withoutGeometry));
    }

    @Test
    void shouldRemoveTheBoundsAndSetTheLastUpdateWhenTheyAreCleared() {
        TransportMap map = map(BOUNDS);

        map.clearBounds(NOW);

        assertThat(map.getMapBounds()).isNull();
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(map.linesByExternalId()).hasSize(2);
    }

    @Test
    void shouldChangeNothingWhenTheBoundsAreClearedAndThereAreNone() {
        TransportMap map = map(null);

        map.clearBounds(NOW);

        assertThat(map.getMapBounds()).isNull();
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @Test
    void shouldAcceptANowEqualToTheLastUpdateWhenTheBoundsAreCleared() {
        TransportMap map = map(BOUNDS);

        assertThatCode(() -> map.clearBounds(STORED_AT)).doesNotThrowAnyException();
        assertThat(map.getMapBounds()).isNull();
    }

    @Test
    void shouldThrowOutdatedUpdateExceptionAndKeepTheBoundsWhenNowIsBeforeTheLastUpdate() {
        TransportMap map = map(BOUNDS);

        assertThatThrownBy(() -> map.clearBounds(STORED_AT.minusSeconds(1))).isInstanceOf(OutdatedUpdateException.class);

        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenTheBoundsAreClearedWithoutNow() {
        assertThatThrownBy(() -> map(BOUNDS).clearBounds(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "by {0}")
    @MethodSource("lineWithGeometryClearers")
    void shouldRemoveTheGeometryOfTheLineAndSetTheLastUpdateKeepingTheRestOfTheLine(
            String reference, BiConsumer<TransportMap, Instant> clearer) {
        TransportMap map = map(BOUNDS);

        clearer.accept(map, NOW);

        Line line = map.findLine("L1");
        assertThat(line.getGeometry()).isNull();
        assertThat(line.getId()).isEqualTo(WITH_GEOMETRY_ID);
        assertThat(line.getName()).isEqualTo(NAME);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
    }

    @ParameterizedTest(name = "by {0}")
    @MethodSource("lineWithoutGeometryClearers")
    void shouldChangeNothingWhenTheGeometryOfALineThatHasNoneIsCleared(String reference, BiConsumer<TransportMap, Instant> clearer) {
        TransportMap map = map(BOUNDS);

        clearer.accept(map, NOW);

        assertThat(map.findLine("L2").getGeometry()).isNull();
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @ParameterizedTest(name = "by {0}")
    @MethodSource("lineWithGeometryClearers")
    void shouldThrowOutdatedUpdateExceptionAndKeepTheGeometryWhenNowIsBeforeTheLastUpdate(
            String reference, BiConsumer<TransportMap, Instant> clearer) {
        TransportMap map = map(BOUNDS);

        assertThatThrownBy(() -> clearer.accept(map, STORED_AT.minusSeconds(1))).isInstanceOf(OutdatedUpdateException.class);

        assertThat(map.findLine("L1").getGeometry()).isEqualTo(GEOMETRY);
    }

    @Test
    void shouldThrowLineNotFoundExceptionWhenTheLineDoesNotExist() {
        TransportMap map = map(BOUNDS);

        assertThatThrownBy(() -> map.clearLineGeometry(new LineId(99L), NOW)).isInstanceOf(LineNotFoundException.class);
        assertThatThrownBy(() -> map.clearLineGeometry("missing", NOW)).isInstanceOf(LineNotFoundException.class);
    }

    @ParameterizedTest(name = "externalId = \"{0}\"")
    @ValueSource(strings = {"", "  "})
    void shouldThrowIllegalArgumentExceptionWhenTheExternalIdIsBlank(String externalId) {
        assertThatThrownBy(() -> map(BOUNDS).clearLineGeometry(externalId, NOW)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentToClearALineGeometryIsNull(String scenario, BiConsumer<TransportMap, Void> call) {
        assertThatThrownBy(() -> call.accept(map(BOUNDS), null)).isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> lineWithGeometryClearers() {
        return Stream.of(
                Arguments.of("line id", (BiConsumer<TransportMap, Instant>) (map, now) -> map.clearLineGeometry(WITH_GEOMETRY_ID, now)),
                Arguments.of("external id", (BiConsumer<TransportMap, Instant>) (map, now) -> map.clearLineGeometry("L1", now)));
    }

    private static Stream<Arguments> lineWithoutGeometryClearers() {
        return Stream.of(
                Arguments.of("line id", (BiConsumer<TransportMap, Instant>) (map, now) -> map.clearLineGeometry(WITHOUT_GEOMETRY_ID, now)),
                Arguments.of("external id", (BiConsumer<TransportMap, Instant>) (map, now) -> map.clearLineGeometry("L2", now)));
    }

    private static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null line id", (BiConsumer<TransportMap, Void>) (map, ignored) -> map.clearLineGeometry((LineId) null, NOW)),
                Arguments.of("null external id", (BiConsumer<TransportMap, Void>) (map, ignored) -> map.clearLineGeometry((String) null, NOW)),
                Arguments.of("null now with line id", (BiConsumer<TransportMap, Void>) (map, ignored) -> map.clearLineGeometry(WITH_GEOMETRY_ID, null)),
                Arguments.of("null now with external id", (BiConsumer<TransportMap, Void>) (map, ignored) -> map.clearLineGeometry("L1", null)));
    }
}
