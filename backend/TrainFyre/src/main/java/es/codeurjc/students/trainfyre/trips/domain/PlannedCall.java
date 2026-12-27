package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.Objects;

/**
 * What the timetable says of a stop of a trip: when the vehicle should arrive and leave.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code stopExternalId} is blank, or the departure is before the arrival
 */
@ValueObject
public record PlannedCall(String stopExternalId, Instant arrival, Instant departure) {

    public PlannedCall {
        Objects.requireNonNull(stopExternalId, "stop external id should not be null");
        if (stopExternalId.isBlank()) throw new IllegalArgumentException("stop external id should not be blank");
        Objects.requireNonNull(arrival, "arrival should not be null");
        Objects.requireNonNull(departure, "departure should not be null");
        if (departure.isBefore(arrival)) throw new IllegalArgumentException("departure should not be before the arrival");
    }
}
