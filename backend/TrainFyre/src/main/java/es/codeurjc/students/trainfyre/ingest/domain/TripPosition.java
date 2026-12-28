package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * Where the vehicle of a trip is. The stop, the coordinates and the platform are {@code null} when the provider does not say
 * them.
 *
 * @throws NullPointerException if {@code tripExternalId} or {@code status} is {@code null}
 * @throws IllegalArgumentException if {@code tripExternalId} is empty or blank
 */
@ValueObject
public record TripPosition(String tripExternalId, VehicleStatus status, String stopExternalId, GeoPoint location, String platform)
        implements TripReport {

    public TripPosition {
        tripExternalId = ExternalId.of(tripExternalId, "trip external id");
        Objects.requireNonNull(status, "status should not be null");
    }
}
