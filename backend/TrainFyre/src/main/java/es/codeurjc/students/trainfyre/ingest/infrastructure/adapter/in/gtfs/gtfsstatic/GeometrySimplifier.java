package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;

/**
 * Reduces the points of a geometry with the Douglas-Peucker algorithm, so the maps that providers publish with
 * thousands of points a line travel and draw lightly.
 */
public final class GeometrySimplifier {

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
        throw new UnsupportedOperationException("not implemented");
    }
}
