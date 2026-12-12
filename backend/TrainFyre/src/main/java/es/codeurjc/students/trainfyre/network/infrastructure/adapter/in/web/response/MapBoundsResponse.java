package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.MapBounds;

/**
 * The rectangle that frames a map, in degrees. Each edge has its own name so a client cannot mix up the order of
 * the corners, which differs between mapping libraries.
 */
public record MapBoundsResponse(double south, double west, double north, double east) {

    public static MapBoundsResponse from(MapBounds bounds) {
        return new MapBoundsResponse(
                bounds.southWest().latitude(),
                bounds.southWest().longitude(),
                bounds.northEast().latitude(),
                bounds.northEast().longitude());
    }

    /** The response for the bounds of a map, or {@code null} if it has none. */
    static MapBoundsResponse ofNullable(MapBounds bounds) {
        return bounds != null ? from(bounds) : null;
    }
}
