package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.zip;
import static org.assertj.core.api.Assertions.assertThat;

class GtfsStaticFeedGeometryTest {

    private static final String ROUTES = "route_id,route_short_name\nR1,1\nR2,2\n";
    private static final String TRIPS_HEADER = "route_id,service_id,trip_id,shape_id\n";
    private static final String SHAPES_HEADER = "shape_id,shape_pt_lat,shape_pt_lon,shape_pt_sequence\n";
    private static final GeoPoint A = new GeoPoint(40.0, -3.0);
    private static final GeoPoint B = new GeoPoint(40.1, -3.1);
    private static final GeoPoint C = new GeoPoint(40.2, -3.2);

    private static LineGeometry geometryOf(GeoPoint... points) {
        return new LineGeometry(List.of(new LinePath(List.of(points))));
    }

    private static GtfsStaticFeed read(String trips, String shapes) throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("routes.txt", ROUTES);
        if (trips != null) files.put("trips.txt", TRIPS_HEADER + trips);
        if (shapes != null) files.put("shapes.txt", SHAPES_HEADER + shapes);
        return GtfsStaticFeed.readWithGeometry(zip(files));
    }

    @Test
    void shouldGiveEachRouteTheShapesOfItsTripsWithTheirPointsInSequenceOrder() throws IOException {
        GtfsStaticFeed feed = read("R1,S,T1,SH1\n", "SH1,40.2,-3.2,3\nSH1,40.0,-3.0,1\nSH1,40.1,-3.1,2\n");

        assertThat(feed.geometryOf("R1")).isEqualTo(geometryOf(A, B, C));
    }

    @Test
    void shouldOrderThePointsByTheNumberOfTheSequenceAndNotByItsText() throws IOException {
        GtfsStaticFeed feed = read("R1,S,T1,SH1\n", "SH1,40.2,-3.2,10\nSH1,40.0,-3.0,2\nSH1,40.1,-3.1,9\n");

        assertThat(feed.geometryOf("R1")).isEqualTo(geometryOf(A, B, C));
    }

    @Test
    void shouldGiveARouteOnePathForEachDifferentShapeInTheOrderOfItsTrips() throws IOException {
        GtfsStaticFeed feed = read(
                "R1,S,T1,GO\nR1,S,T2,BACK\nR1,S,T3,GO\n",
                "GO,40.0,-3.0,1\nGO,40.1,-3.1,2\nBACK,40.1,-3.1,1\nBACK,40.0,-3.0,2\n");

        assertThat(feed.geometryOf("R1")).isEqualTo(new LineGeometry(List.of(
                new LinePath(List.of(A, B)), new LinePath(List.of(B, A)))));
    }

    @Test
    void shouldGiveARouteOnePathWhenTwoShapesHaveTheSamePoints() throws IOException {
        GtfsStaticFeed feed = read(
                "R1,S,T1,SH1\nR1,S,T2,SH2\n",
                "SH1,40.0,-3.0,1\nSH1,40.1,-3.1,2\nSH2,40.0,-3.0,1\nSH2,40.1,-3.1,2\n");

        assertThat(feed.geometryOf("R1")).isEqualTo(geometryOf(A, B));
    }

    @Test
    void shouldGiveEachRouteItsOwnShapes() throws IOException {
        GtfsStaticFeed feed = read(
                "R1,S,T1,SH1\nR2,S,T2,SH2\n",
                "SH1,40.0,-3.0,1\nSH1,40.1,-3.1,2\nSH2,40.1,-3.1,1\nSH2,40.2,-3.2,2\n");

        assertThat(feed.geometryOf("R1")).isEqualTo(geometryOf(A, B));
        assertThat(feed.geometryOf("R2")).isEqualTo(geometryOf(B, C));
    }

    @Test
    void shouldGiveNoGeometryToARouteWithoutTripsWithoutShapeOrWithAnUnknownShape() throws IOException {
        GtfsStaticFeed feed = read("R1,S,T1,\nR2,S,T2,MISSING\n", "SH1,40.0,-3.0,1\nSH1,40.1,-3.1,2\n");

        assertThat(feed.geometryOf("R1")).isNull();
        assertThat(feed.geometryOf("R2")).isNull();
        assertThat(feed.geometryOf("UNKNOWN")).isNull();
    }

    @Test
    void shouldIgnoreTheShapesWithLessThanTwoValidPointsAndTheRowsWithInvalidCoordinates() throws IOException {
        GtfsStaticFeed feed = read(
                "R1,S,T1,ONE\nR2,S,T2,DIRTY\n",
                "ONE,40.0,-3.0,1\nDIRTY,40.0,-3.0,1\nDIRTY,abc,-3.1,2\nDIRTY,95.0,-3.1,3\nDIRTY,40.1,-3.1,4\nDIRTY,40.1,-3.1,x\n");

        assertThat(feed.geometryOf("R1")).isNull();
        assertThat(feed.geometryOf("R2")).isEqualTo(geometryOf(A, B));
    }

    @Test
    void shouldReadTheRoutesAndGiveNoGeometryWhenTheFeedHasNoTripsOrNoShapes() throws IOException {
        assertThat(read(null, null).routes()).hasSize(2);
        assertThat(read("R1,S,T1,SH1\n", null).geometryOf("R1")).isNull();
        assertThat(read(null, "SH1,40.0,-3.0,1\nSH1,40.1,-3.1,2\n").geometryOf("R1")).isNull();
    }

    @Test
    void shouldReadTheFilesWhateverTheirOrderInTheZipAndWithAByteOrderMark() throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("shapes.txt", "\uFEFF" + SHAPES_HEADER + "SH1,40.0,-3.0,1\r\nSH1,40.1,-3.1,2\r\n");
        files.put("trips.txt", "\uFEFF" + TRIPS_HEADER + "R1,S,T1,SH1\r\n");
        files.put("routes.txt", ROUTES);

        assertThat(GtfsStaticFeed.readWithGeometry(zip(files)).geometryOf("R1")).isEqualTo(geometryOf(A, B));
    }

    @Test
    void shouldNotReadTheGeometryWhenOnlyTheRoutesAreAsked() throws IOException {
        Map<String, String> files = Map.of(
                "routes.txt", ROUTES,
                "trips.txt", TRIPS_HEADER + "R1,S,T1,SH1\n",
                "shapes.txt", SHAPES_HEADER + "SH1,40.0,-3.0,1\nSH1,40.1,-3.1,2\n");

        GtfsStaticFeed feed = GtfsStaticFeed.read(zip(files));

        assertThat(feed.routes()).hasSize(2);
        assertThat(feed.geometryOf("R1")).isNull();
    }

    @Test
    void shouldFindTheColumnsWhoseNamesAreFollowedBySpacesAsRenfePublishesThem() throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("routes.txt", ROUTES);
        files.put("trips.txt", "route_id,service_id,trip_id,shape_id" + " ".repeat(20) + "\nR1,S,T1,SH1" + " ".repeat(20) + "\n");
        files.put("shapes.txt", SHAPES_HEADER.stripTrailing() + " ".repeat(5) + "\nSH1,40.0,-3.0,1\nSH1,40.1,-3.1,2\n");

        assertThat(GtfsStaticFeed.readWithGeometry(zip(files)).geometryOf("R1")).isEqualTo(geometryOf(A, B));
    }
}
