package es.codeurjc.students.trainfyre.network.domain;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransportMapSynchronizationTest {

    private static final DataSource SOURCE = new DataSource("emt-madrid", "madrid");
    private static final MapMetadata METADATA =
            new MapMetadata(SOURCE, "EMT Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.emtmadrid.es"));
    private static final Instant STORED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final LineName NAME_27 = new LineName("27", "Embajadores - Castilla");
    private static final LineName NAME_44 = new LineName("44", "Cibeles - Hortaleza");
    private static final LineColors BLUE = new LineColors(new HexColor("0178BC"), new HexColor("FFFFFF"));
    private static final LineColors GREEN = new LineColors(new HexColor("00FF00"), new HexColor("000000"));
    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
    private static final MapBounds OTHER_BOUNDS = new MapBounds(new GeoPoint(40.0, -4.0), new GeoPoint(41.0, -3.0));

    private static Line stored(long id, String externalId, LineName name) {
        return Line.reconstitute(new LineId(id), externalId, new LineData(name, LineType.BUS, BLUE));
    }

    private static Line reported(String externalId, LineName name) {
        return Line.createLine(externalId, name, LineType.BUS, BLUE);
    }

    private static TransportMap storedMap() {
        return TransportMap.reconstitute(new MapId(UUID.randomUUID()), 4L, METADATA, STORED_AT,
                List.of(stored(1L, "027", NAME_27), stored(2L, "044", NAME_44)));
    }

    private static List<Line> sameLines() {
        return List.of(reported("027", NAME_27), reported("044", NAME_44));
    }

    @Test
    void shouldReturnFalseAndChangeNothingWhenTheReportIsTheSameAsTheMap() {
        TransportMap map = storedMap();

        boolean changed = map.synchronizeWith(METADATA, sameLines(), NOW);

        assertThat(changed).isFalse();
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
        assertThat(map.getMapMetadata()).isEqualTo(METADATA);
        assertThat(map.linesByExternalId()).hasSize(2);
    }

    @Test
    void shouldIgnoreTheOrderOfTheReportedLines() {
        TransportMap map = storedMap();

        assertThat(map.synchronizeWith(METADATA, List.of(reported("044", NAME_44), reported("027", NAME_27)), NOW)).isFalse();
    }

    @Test
    void shouldReplaceTheMetadataAndSetTheLastUpdateWhenTheMetadataDiffers() {
        TransportMap map = storedMap();
        MapMetadata renamed = new MapMetadata(SOURCE, "EMT Madrid bus", ZoneId.of("Europe/Madrid"), null, null);

        boolean changed = map.synchronizeWith(renamed, sameLines(), NOW);

        assertThat(changed).isTrue();
        assertThat(map.getMapMetadata()).isEqualTo(renamed);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldAddTheReportedLinesTheMapDoesNotHaveWithoutIdAndSetTheLastUpdate() {
        TransportMap map = storedMap();

        boolean changed = map.synchronizeWith(METADATA, List.of(reported("027", NAME_27), reported("044", NAME_44), reported("N1", new LineName("N1", "Night"))), NOW);

        assertThat(changed).isTrue();
        assertThat(map.findLine("N1").getId()).isNull();
        assertThat(map.findLine("N1").getName()).isEqualTo(new LineName("N1", "Night"));
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(map.linesByExternalId()).hasSize(3);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("linesThatDifferFromTheStoredOne")
    void shouldUpdateTheLineThatExistsKeepingItsIdWhenItsNameTypeOrColorsDiffer(String difference, Line changedLine) {
        TransportMap map = storedMap();

        boolean changed = map.synchronizeWith(METADATA, List.of(changedLine, reported("044", NAME_44)), NOW);

        Line line = map.findLine("027");
        assertThat(changed).isTrue();
        assertThat(line.getId()).isEqualTo(new LineId(1L));
        assertThat(line.getName()).isEqualTo(changedLine.getName());
        assertThat(line.getType()).isEqualTo(changedLine.getType());
        assertThat(line.getColors()).isEqualTo(changedLine.getColors());
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldKeepTheLinesTheReportDoesNotMention() {
        TransportMap map = storedMap();

        boolean changed = map.synchronizeWith(METADATA, List.of(reported("027", NAME_27)), NOW);

        assertThat(changed).isFalse();
        assertThat(map.linesByExternalId()).extracting(Line::getExternalId).containsExactlyInAnyOrder("027", "044");
        assertThat(map.findLine(new LineId(2L)).getExternalId()).isEqualTo("044");
    }

    @Test
    void shouldIgnoreTheIdOfAReportedLine() {
        TransportMap map = storedMap();
        Line withAnotherId = stored(99L, "N1", new LineName("N1", "Night"));

        map.synchronizeWith(METADATA, List.of(withAnotherId), NOW);

        assertThat(map.findLine("N1").getId()).isNull();
    }

    @Test
    void shouldAcceptANowEqualToTheLastUpdate() {
        TransportMap map = storedMap();
        MapMetadata renamed = new MapMetadata(SOURCE, "Other", ZoneId.of("Europe/Madrid"), null, null);

        assertThat(map.synchronizeWith(renamed, sameLines(), STORED_AT)).isTrue();
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @Test
    void shouldThrowOutdatedUpdateExceptionAndChangeNothingWhenNowIsBeforeTheLastUpdate() {
        TransportMap map = storedMap();
        MapMetadata renamed = new MapMetadata(SOURCE, "Other", ZoneId.of("Europe/Madrid"), null, null);

        assertThatThrownBy(() -> map.synchronizeWith(renamed, List.of(reported("N1", NAME_27)), STORED_AT.minusSeconds(1)))
                .isInstanceOf(OutdatedUpdateException.class);

        assertThat(map.getMapMetadata()).isEqualTo(METADATA);
        assertThat(map.linesByExternalId()).hasSize(2);
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @Test
    void shouldThrowDuplicateLineExceptionAndChangeNothingWhenTwoReportedLinesShareTheExternalId() {
        TransportMap map = storedMap();
        MapMetadata renamed = new MapMetadata(SOURCE, "Other", ZoneId.of("Europe/Madrid"), null, null);
        List<Line> lines = List.of(reported("N1", NAME_27), reported("N1", NAME_44));

        assertThatThrownBy(() -> map.synchronizeWith(renamed, lines, NOW)).isInstanceOf(DuplicateLineException.class);

        assertThat(map.getMapMetadata()).isEqualTo(METADATA);
        assertThat(map.linesByExternalId()).hasSize(2);
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    private static LineGeometry geometry(double latitude) {
        return new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(latitude, -3.0), new GeoPoint(latitude + 0.1, -3.1)))));
    }

    private static Line storedWithGeometry(long id, String externalId, LineName name, LineGeometry geometry) {
        return Line.reconstitute(new LineId(id), externalId, new LineData(name, LineType.BUS, BLUE, geometry, null));
    }

    private static Line reportedWithGeometry(String externalId, LineName name, LineGeometry geometry) {
        return Line.createLine(externalId, new LineData(name, LineType.BUS, BLUE, geometry, null));
    }

    private static TransportMap storedMapWith(MapBounds bounds, Line... lines) {
        return TransportMap.reconstitute(new MapId(UUID.randomUUID()), 4L, METADATA, bounds, STORED_AT, List.of(lines));
    }
    @Test
    void shouldSetTheReportedBoundsAndTheLastUpdateWhenTheMapHadNone() {
        TransportMap map = storedMapWith(null, stored(1L, "027", NAME_27));

        boolean changed = map.synchronizeWith(METADATA, BOUNDS, List.of(reported("027", NAME_27)), NOW);

        assertThat(changed).isTrue();
        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldReplaceTheBoundsWhenTheReportedOnesDiffer() {
        TransportMap map = storedMapWith(BOUNDS, stored(1L, "027", NAME_27));

        boolean changed = map.synchronizeWith(METADATA, OTHER_BOUNDS, List.of(reported("027", NAME_27)), NOW);

        assertThat(changed).isTrue();
        assertThat(map.getMapBounds()).isEqualTo(OTHER_BOUNDS);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldReturnFalseWhenTheReportedBoundsAreTheStoredOnes() {
        TransportMap map = storedMapWith(BOUNDS, stored(1L, "027", NAME_27));

        assertThat(map.synchronizeWith(METADATA, BOUNDS, List.of(reported("027", NAME_27)), NOW)).isFalse();
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @Test
    void shouldKeepTheStoredBoundsWhenTheReportHasNone() {
        TransportMap map = storedMapWith(BOUNDS, stored(1L, "027", NAME_27));

        boolean changed = map.synchronizeWith(METADATA, null, List.of(reported("027", NAME_27)), NOW);

        assertThat(changed).isFalse();
        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @Test
    void shouldAddTheReportedLineWithItsGeometry() {
        TransportMap map = storedMapWith(null, stored(1L, "027", NAME_27));

        boolean changed = map.synchronizeWith(METADATA, null,
                List.of(reported("027", NAME_27), reportedWithGeometry("N1", NAME_44, geometry(40.0))), NOW);

        assertThat(changed).isTrue();
        assertThat(map.findLine("N1").getGeometry()).isEqualTo(geometry(40.0));
    }

    @Test
    void shouldGiveTheReportedGeometryToTheLineThatHadNoneKeepingItsId() {
        TransportMap map = storedMapWith(null, stored(1L, "027", NAME_27));

        boolean changed = map.synchronizeWith(METADATA, null, List.of(reportedWithGeometry("027", NAME_27, geometry(40.0))), NOW);

        assertThat(changed).isTrue();
        assertThat(map.findLine("027").getGeometry()).isEqualTo(geometry(40.0));
        assertThat(map.findLine("027").getId()).isEqualTo(new LineId(1L));
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldReplaceTheGeometryOfTheLineWhenTheReportedOneDiffers() {
        TransportMap map = storedMapWith(null, storedWithGeometry(1L, "027", NAME_27, geometry(40.0)));

        boolean changed = map.synchronizeWith(METADATA, null, List.of(reportedWithGeometry("027", NAME_27, geometry(41.0))), NOW);

        assertThat(changed).isTrue();
        assertThat(map.findLine("027").getGeometry()).isEqualTo(geometry(41.0));
    }

    @Test
    void shouldReturnFalseWhenTheReportedGeometryIsTheStoredOne() {
        TransportMap map = storedMapWith(null, storedWithGeometry(1L, "027", NAME_27, geometry(40.0)));

        assertThat(map.synchronizeWith(METADATA, null, List.of(reportedWithGeometry("027", NAME_27, geometry(40.0))), NOW)).isFalse();
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @Test
    void shouldKeepTheStoredGeometryWhenTheReportedLineHasNone() {
        TransportMap map = storedMapWith(null, storedWithGeometry(1L, "027", NAME_27, geometry(40.0)));

        boolean changed = map.synchronizeWith(METADATA, null, List.of(reported("027", NAME_27)), NOW);

        assertThat(changed).isFalse();
        assertThat(map.findLine("027").getGeometry()).isEqualTo(geometry(40.0));
    }

    @Test
    void shouldThrowOutdatedUpdateExceptionAndKeepTheBoundsWhenNowIsBeforeTheLastUpdate() {
        TransportMap map = storedMapWith(BOUNDS, stored(1L, "027", NAME_27));

        assertThatThrownBy(() -> map.synchronizeWith(METADATA, OTHER_BOUNDS, List.of(reported("027", NAME_27)), STORED_AT.minusSeconds(1)))
                .isInstanceOf(OutdatedUpdateException.class);

        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentOrALineIsNullAlsoWithBounds(String scenario, MapMetadata metadata, List<Line> lines, Instant now) {
        TransportMap map = storedMap();

        assertThatThrownBy(() -> map.synchronizeWith(metadata, BOUNDS, lines, now)).isInstanceOf(NullPointerException.class);
    }


    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentOrALineIsNull(String scenario, MapMetadata metadata, List<Line> lines, Instant now) {
        TransportMap map = storedMap();

        assertThatThrownBy(() -> map.synchronizeWith(metadata, lines, now)).isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> linesThatDifferFromTheStoredOne() {
        return Stream.of(
                Arguments.of("name", Line.createLine("027", new LineName("27", "Changed"), LineType.BUS, BLUE)),
                Arguments.of("type", Line.createLine("027", NAME_27, LineType.TRAM, BLUE)),
                Arguments.of("colors", Line.createLine("027", NAME_27, LineType.BUS, GREEN)));
    }

    private static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("metadata", null, sameLines(), NOW),
                Arguments.of("lines", METADATA, null, NOW),
                Arguments.of("now", METADATA, sameLines(), null),
                Arguments.of("a line", METADATA, Arrays.asList(reported("027", NAME_27), null), NOW));
    }
}
