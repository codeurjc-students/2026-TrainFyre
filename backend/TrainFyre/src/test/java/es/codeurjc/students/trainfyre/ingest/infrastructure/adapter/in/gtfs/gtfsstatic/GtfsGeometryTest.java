package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GtfsGeometryTest {

    private static final double TOLERANCE = 5;
    private static final GeoPoint SOUTH_WEST = new GeoPoint(40.000, -3.100);
    private static final GeoPoint MIDDLE = new GeoPoint(40.001, -3.100);
    private static final GeoPoint NORTH = new GeoPoint(40.002, -3.100);
    private static final GeoPoint EAST = new GeoPoint(40.001, -3.000);
    private static final LinePath STRAIGHT = new LinePath(List.of(SOUTH_WEST, MIDDLE, NORTH));
    private static final LinePath BACK = new LinePath(List.of(NORTH, MIDDLE, SOUTH_WEST));
    private static final LinePath SIDE = new LinePath(List.of(SOUTH_WEST, EAST));

    private static GtfsStaticFeed feedWith(Map<String, LineGeometry> geometries) {
        return new GtfsStaticFeed(List.of(), geometries);
    }

    private static ReportedLine lineWith(String externalId, LineGeometry geometry) {
        return new ReportedLine(externalId, new LineName(externalId, externalId), TransportMode.BUS, null, geometry);
    }

    @Test
    void shouldGiveTheSimplifiedGeometryOfASingleRoute() {
        LineGeometry geometry = GtfsGeometry.of(feedWith(Map.of("R1", new LineGeometry(List.of(STRAIGHT)))), List.of("R1"), TOLERANCE);

        assertThat(geometry).isEqualTo(new LineGeometry(List.of(new LinePath(List.of(SOUTH_WEST, NORTH)))));
    }

    @Test
    void shouldJoinTheDistinctPathsOfSeveralRoutesInTheOrderOfTheRoutesWithoutRepeatingAny() {
        GtfsStaticFeed feed = feedWith(Map.of(
                "R1", new LineGeometry(List.of(STRAIGHT, SIDE)),
                "R2", new LineGeometry(List.of(SIDE, BACK))));

        assertThat(GtfsGeometry.of(feed, List.of("R1", "R2"), TOLERANCE)).isEqualTo(new LineGeometry(List.of(
                new LinePath(List.of(SOUTH_WEST, NORTH)), SIDE, new LinePath(List.of(NORTH, SOUTH_WEST)))));
    }

    @Test
    void shouldSkipTheRoutesWithoutGeometry() {
        GtfsStaticFeed feed = feedWith(Map.of("R2", new LineGeometry(List.of(SIDE))));

        assertThat(GtfsGeometry.of(feed, List.of("R1", "R2"), TOLERANCE)).isEqualTo(new LineGeometry(List.of(SIDE)));
    }

    @Test
    void shouldGiveNoGeometryWhenNoRouteHasIt() {
        assertThat(GtfsGeometry.of(feedWith(Map.of()), List.of("R1", "R2"), TOLERANCE)).isNull();
        assertThat(GtfsGeometry.of(feedWith(Map.of()), List.of(), TOLERANCE)).isNull();
    }

    @Test
    void shouldRejectNullFeedAndNullRouteIds() {
        assertThatThrownBy(() -> GtfsGeometry.of(null, List.of(), TOLERANCE)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> GtfsGeometry.of(feedWith(Map.of()), null, TOLERANCE)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectAToleranceThatIsNotPositive() {
        assertThatThrownBy(() -> GtfsGeometry.of(feedWith(Map.of()), List.of("R1"), 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldGiveAsBoundsTheSmallestRectangleThatContainsEveryGeometry() {
        List<ReportedLine> lines = List.of(
                lineWith("R1", new LineGeometry(List.of(STRAIGHT))),
                lineWith("R2", new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.0005, -3.2), EAST))))));

        assertThat(GtfsGeometry.boundsOf(lines)).isEqualTo(new MapBounds(new GeoPoint(40.000, -3.200), new GeoPoint(40.002, -3.000)));
    }

    @Test
    void shouldGiveNoBoundsWhenNoLineHasGeometry() {
        assertThat(GtfsGeometry.boundsOf(List.of(lineWith("R1", null)))).isNull();
        assertThat(GtfsGeometry.boundsOf(List.of())).isNull();
    }
}
