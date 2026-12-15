package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * A point of the Earth in degrees (WGS84, the system of GPS and GeoJSON). The latitude goes from -90 to 90 and the
 * longitude from -180 to 180, both finite. It is always written latitude first, which is the opposite order of
 * GeoJSON and of the spatial libraries, so whoever converts to them must swap it.
 */
@ValueObject
public record GeoPoint(double latitude, double longitude) {

    private static final double MAX_LATITUDE = 90;
    private static final double MAX_LONGITUDE = 180;

    public GeoPoint {
        requireWithin(latitude, MAX_LATITUDE, "latitude");
        requireWithin(longitude, MAX_LONGITUDE, "longitude");
    }

    private static void requireWithin(double degrees, double limit, String name) {
        if (Double.isNaN(degrees) || Math.abs(degrees) > limit) {
            throw new IllegalArgumentException(name + " should be a number between -" + limit + " and " + limit);
        }
    }
}
