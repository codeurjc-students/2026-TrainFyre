package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reduces the points of a geometry with the Douglas-Peucker algorithm, so the maps that providers publish with
 * thousands of points a line travel and draw lightly. Distances are measured on a plane around each path, which
 * is exact enough for the few kilometres of a city line.
 */
public final class GeometrySimplifier {

    private static final double METERS_PER_DEGREE = 111_320;

    private GeometrySimplifier() {
    }

    /**
     * A geometry with the same paths in the same order, each with the fewest points that keep every removed point
     * within {@code toleranceMeters} of the simplified path. The first and last point of each path are kept.
     *
     * @throws NullPointerException if {@code geometry} is {@code null}
     * @throws IllegalArgumentException if {@code toleranceMeters} is not a positive number
     */
    public static LineGeometry simplify(LineGeometry geometry, double toleranceMeters) {
        Objects.requireNonNull(geometry, "geometry should not be null");
        if (Double.isNaN(toleranceMeters) || toleranceMeters <= 0 || Double.isInfinite(toleranceMeters)) {
            throw new IllegalArgumentException("tolerance should be a positive number of meters");
        }

        return new LineGeometry(geometry.paths().stream().map(path -> simplify(path, toleranceMeters)).toList());
    }

    private static LinePath simplify(LinePath path, double toleranceMeters) {
        List<GeoPoint> points = path.points();
        boolean[] kept = new boolean[points.size()];
        kept[0] = true;
        kept[points.size() - 1] = true;
        markFarthestPoints(points, 0, points.size() - 1, toleranceMeters, kept);

        List<GeoPoint> simplified = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            if (kept[i]) simplified.add(points.get(i));
        }
        return new LinePath(simplified);
    }

    private static void markFarthestPoints(List<GeoPoint> points, int from, int to, double toleranceMeters, boolean[] kept) {
        int farthest = -1;
        double farthestDistance = toleranceMeters;
        for (int i = from + 1; i < to; i++) {
            double distance = distanceToSegment(points.get(i), points.get(from), points.get(to));
            if (distance > farthestDistance) {
                farthest = i;
                farthestDistance = distance;
            }
        }
        if (farthest < 0) return;

        kept[farthest] = true;
        markFarthestPoints(points, from, farthest, toleranceMeters, kept);
        markFarthestPoints(points, farthest, to, toleranceMeters, kept);
    }

    /** Meters from {@code point} to the segment, on a plane whose scale is the one at the latitude of the segment. */
    private static double distanceToSegment(GeoPoint point, GeoPoint start, GeoPoint end) {
        double longitudeScale = Math.cos(Math.toRadians((start.latitude() + end.latitude()) / 2));
        double px = (point.longitude() - start.longitude()) * longitudeScale;
        double py = point.latitude() - start.latitude();
        double dx = (end.longitude() - start.longitude()) * longitudeScale;
        double dy = end.latitude() - start.latitude();

        double lengthSquared = dx * dx + dy * dy;
        double along = lengthSquared == 0 ? 0 : Math.clamp((px * dx + py * dy) / lengthSquared, 0, 1);
        return Math.hypot(px - along * dx, py - along * dy) * METERS_PER_DEGREE;
    }
}
