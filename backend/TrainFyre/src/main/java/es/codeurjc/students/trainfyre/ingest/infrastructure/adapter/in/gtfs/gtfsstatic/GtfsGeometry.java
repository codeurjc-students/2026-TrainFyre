package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * What the strategies share to turn the shapes of a feed into the geometry of their lines and the bounds of
 * their maps.
 */
public final class GtfsGeometry {

    private GtfsGeometry() {
    }

    /**
     * The geometry of a line that is made of several routes: their distinct paths, in the order of the routes,
     * simplified to the tolerance. {@code null} if none of the routes has a geometry.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if {@code toleranceMeters} is not a positive number
     */
    public static LineGeometry of(GtfsStaticFeed feed, Collection<String> routeIds, double toleranceMeters) {
        Objects.requireNonNull(feed, "feed should not be null");
        Objects.requireNonNull(routeIds, "route ids should not be null");

        Set<LinePath> paths = new LinkedHashSet<>();
        for (String routeId : routeIds) {
            LineGeometry geometry = feed.geometryOf(routeId);
            if (geometry != null) paths.addAll(geometry.paths());
        }
        LineGeometry joined = paths.isEmpty() ? null : new LineGeometry(List.copyOf(paths));

        return joined == null ? checkedNull(toleranceMeters) : GeometrySimplifier.simplify(joined, toleranceMeters);
    }

    /** The smallest rectangle that contains every point of the geometries of the lines, {@code null} if none has one. */
    public static MapBounds boundsOf(List<ReportedLine> lines) {
        List<GeoPoint> points = lines.stream()
                .map(ReportedLine::geometry)
                .filter(Objects::nonNull)
                .flatMap(geometry -> geometry.paths().stream())
                .flatMap(path -> path.points().stream())
                .toList();
        if (points.isEmpty()) return null;

        return new MapBounds(
                new GeoPoint(extreme(points, GeoPoint::latitude, true), extreme(points, GeoPoint::longitude, true)),
                new GeoPoint(extreme(points, GeoPoint::latitude, false), extreme(points, GeoPoint::longitude, false)));
    }

    private static double extreme(List<GeoPoint> points, ToDoubleFunction<GeoPoint> coordinate, boolean minimum) {
        var values = points.stream().mapToDouble(coordinate);
        return (minimum ? values.min() : values.max()).orElseThrow();
    }

    /** Validates the tolerance even when there is nothing to simplify, so a wrong one never goes unnoticed. */
    private static LineGeometry checkedNull(double toleranceMeters) {
        if (Double.isNaN(toleranceMeters) || toleranceMeters <= 0 || Double.isInfinite(toleranceMeters)) {
            throw new IllegalArgumentException("tolerance should be a positive number of meters");
        }
        return null;
    }
}
