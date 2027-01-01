package es.codeurjc.students.trainfyre.network.domain;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransportMapStopsTest {

    private static final MapMetadata METADATA =
            new MapMetadata(new DataSource("renfe", "10"), "Renfe Cercanías Madrid", ZoneId.of("Europe/Madrid"), "ES", null);
    private static final Instant STORED_AT = Instant.parse("2026-12-29T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-30T10:00:00Z");
    private static final LineColors COLORS = LineColors.defaultFor("C5");

    private static LineStops stops(String... externalIds) {
        return new LineStops(List.of(new StopSequence(null, List.of(externalIds))), List.of(externalIds));
    }

    private static Line reported(String externalId, LineStops stops) {
        return Line.createLine(externalId, new LineData(new LineName(externalId, null), LineType.RAIL, COLORS, null, stops));
    }

    private static TransportMap mapWith(Line... lines) {
        return TransportMap.createTransportMap(METADATA, List.of(lines), STORED_AT);
    }

    private static List<Stop> stopsNamed(String prefix, String... externalIds) {
        return Arrays.stream(externalIds)
                .map(externalId -> new Stop(externalId, null, prefix + externalId, new GeoPoint(40.0, -3.0)))
                .toList();
    }

    @Test
    void shouldAddAReportedLineWithItsStops() {
        TransportMap map = mapWith();

        map.synchronizeWith(METADATA, List.of(reported("C5", stops("A", "B"))), NOW);

        assertThat(map.findLine("C5").getStops()).isEqualTo(stops("A", "B"));
    }

    @Test
    void shouldGiveTheReportedStopsToTheLineWhenTheyDiffer() {
        TransportMap map = mapWith(reported("C1", null), reported("C5", stops("A", "B")));

        boolean changed = map.synchronizeWith(METADATA, List.of(reported("C1", stops("C", "D")), reported("C5", stops("A", "B", "C"))), NOW);

        assertThat(changed).isTrue();
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(map.findLine("C1").getStops()).isEqualTo(stops("C", "D"));
        assertThat(map.findLine("C5").getStops()).isEqualTo(stops("A", "B", "C"));
    }

    @Test
    void shouldKeepTheStopsOfTheLineWhenTheyAreTheSameOrTheReportHasNone() {
        TransportMap map = mapWith(reported("C1", stops("C", "D")), reported("C5", stops("A", "B")));

        boolean changed = map.synchronizeWith(METADATA, List.of(reported("C1", null), reported("C5", stops("A", "B"))), NOW);

        assertThat(changed).isFalse();
        assertThat(map.findLine("C1").getStops()).isEqualTo(stops("C", "D"));
        assertThat(map.findLine("C5").getStops()).isEqualTo(stops("A", "B"));
    }

    @Test
    void shouldTakeTheReportedStopsOfItsLines() {
        TransportMap map = mapWith(reported("C5", stops("A", "B")));

        assertThat(map.stopsOfItsLines(stopsNamed("Old ", "A"), stopsNamed("New ", "A", "B")))
                .containsExactlyInAnyOrderElementsOf(stopsNamed("New ", "A", "B"));
    }

    @Test
    void shouldKeepTheStoredStopsThatTheReportDoesNotHaveWhileALineStopsThere() {
        TransportMap map = mapWith(reported("C1", stops("C", "D")), reported("C5", stops("A", "B")), reported("C9", null));

        assertThat(map.stopsOfItsLines(stopsNamed("Old ", "A", "C", "D"), stopsNamed("New ", "A", "B")))
                .containsExactlyInAnyOrder(
                        stopsNamed("New ", "A").getFirst(), stopsNamed("New ", "B").getFirst(),
                        stopsNamed("Old ", "C").getFirst(), stopsNamed("Old ", "D").getFirst());
    }

    @Test
    void shouldForgetTheStopsWhereNoLineStops() {
        TransportMap map = mapWith(reported("C5", stops("A", "B")));

        assertThat(map.stopsOfItsLines(stopsNamed("Old ", "A", "B", "C"), stopsNamed("New ", "D")))
                .containsExactlyInAnyOrderElementsOf(stopsNamed("Old ", "A", "B"));
    }

    @Test
    void shouldKeepTheStopsOfALineWhenAnAdministratorChangesItsName() {
        TransportMap map = mapWith(reported("C5", stops("A", "B")));

        map.updateLine(new LineRef.ByExternalId("C5"), new LineChanges(new LineName("C5", "Humanes - Móstoles"), null, null), NOW);

        assertThat(map.findLine("C5").getStops()).isEqualTo(stops("A", "B"));
    }
}
