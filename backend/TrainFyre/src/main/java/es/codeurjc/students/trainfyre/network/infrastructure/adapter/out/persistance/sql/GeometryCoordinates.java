package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LinePath;

import java.util.List;

/**
 * Converts a {@link LineGeometry} to the coordinates of a GeoJSON {@code MultiLineString}, the form in which it is
 * stored: a list of paths, each a list of {@code [longitude, latitude]} pairs. This is the only place that swaps the
 * order of the domain, which is latitude first, so the stored value can be read as GeoJSON or loaded into a spatial
 * column later on without changing it.
 */
final class GeometryCoordinates {

    private static final int LONGITUDE = 0;
    private static final int LATITUDE = 1;

    private GeometryCoordinates() {
    }

    static List<List<List<Double>>> from(LineGeometry geometry) {
        return geometry.paths().stream()
                .map(path -> path.points().stream().map(GeometryCoordinates::pairOf).toList())
                .toList();
    }

    static LineGeometry toGeometry(List<List<List<Double>>> coordinates) {
        return new LineGeometry(coordinates.stream()
                .map(path -> new LinePath(path.stream().map(GeometryCoordinates::pointOf).toList()))
                .toList());
    }

    private static List<Double> pairOf(GeoPoint point) {
        return List.of(point.longitude(), point.latitude());
    }

    private static GeoPoint pointOf(List<Double> pair) {
        return new GeoPoint(pair.get(LATITUDE), pair.get(LONGITUDE));
    }
}
