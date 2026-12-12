package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;

import java.util.Collection;
import java.util.List;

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
        throw new UnsupportedOperationException("not implemented");
    }

    /** The smallest rectangle that contains every point of the geometries of the lines, {@code null} if none has one. */
    public static MapBounds boundsOf(List<ReportedLine> lines) {
        throw new UnsupportedOperationException("not implemented");
    }
}
