package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GeometryCoordinatesTest {

    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(
            new LinePath(List.of(new GeoPoint(40.4, -3.7), new GeoPoint(40.5, -3.6))),
            new LinePath(List.of(new GeoPoint(41.0, -4.0), new GeoPoint(41.1, -4.1)))));
    private static final List<List<List<Double>>> GEOJSON_COORDINATES = List.of(
            List.of(List.of(-3.7, 40.4), List.of(-3.6, 40.5)),
            List.of(List.of(-4.0, 41.0), List.of(-4.1, 41.1)));

    @Test
    void shouldWriteEachPointAsLongitudeThenLatitudeKeepingThePathsAndPointsInOrder() {
        assertThat(GeometryCoordinates.from(GEOMETRY)).isEqualTo(GEOJSON_COORDINATES);
    }

    @Test
    void shouldReadLongitudeThenLatitudeBackIntoTheSameGeometry() {
        assertThat(GeometryCoordinates.toGeometry(GEOJSON_COORDINATES)).isEqualTo(GEOMETRY);
    }
}
