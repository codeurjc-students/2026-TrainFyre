package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.Objects;

/**
 * A stop of a planned trip, identified by the external id of the provider, which is stripped, and when the vehicle arrives and
 * leaves.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code stopExternalId} is empty or blank, or the departure is before the arrival
 */
@ValueObject
public record ScheduledCall(String stopExternalId, Instant arrival, Instant departure) {

    public ScheduledCall {
        Objects.requireNonNull(stopExternalId, "stop external id should not be null");
        stopExternalId = stopExternalId.strip();
        if (stopExternalId.isEmpty()) throw new IllegalArgumentException("stop external id should not be empty or blank");
        Objects.requireNonNull(arrival, "arrival should not be null");
        Objects.requireNonNull(departure, "departure should not be null");
        if (departure.isBefore(arrival)) throw new IllegalArgumentException("departure should not be before the arrival");
    }
}
