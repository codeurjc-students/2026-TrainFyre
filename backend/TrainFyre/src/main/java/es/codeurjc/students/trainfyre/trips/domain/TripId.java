package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;
import java.util.Objects;

/**
 * What identifies a trip: the id that its provider gives it inside a map and the service day, because a provider may repeat
 * the same id every day.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code tripExternalId} is blank
 */
@ValueObject
public record TripId(String provider, String mapExternalId, String tripExternalId, LocalDate serviceDate) {

    public TripId {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(mapExternalId, "map external id should not be null");
        Objects.requireNonNull(tripExternalId, "trip external id should not be null");
        if (tripExternalId.isBlank()) throw new IllegalArgumentException("trip external id should not be blank");
        Objects.requireNonNull(serviceDate, "service date should not be null");
    }
}
