package es.codeurjc.students.trainfyre.trips.domain.event;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.Objects;

/**
 * How a trip was planned and how it went.
 *
 * @param departure when it should leave its first stop
 * @param arrival when it should arrive at its last stop
 * @param skippedCalls the stops where it did not stop
 * @param finalDelay how late it was at the end, or {@code null} if it is not known
 * @throws NullPointerException if any value but the delay is {@code null}
 * @throws IllegalArgumentException if {@code skippedCalls} is negative
 */
@ValueObject
public record TripSummary(String tripExternalId, Instant departure, Instant arrival, boolean cancelled, int skippedCalls,
                          FinalDelay finalDelay) {

    public TripSummary {
        Objects.requireNonNull(tripExternalId, "trip external id should not be null");
        Objects.requireNonNull(departure, "departure should not be null");
        Objects.requireNonNull(arrival, "arrival should not be null");
        if (skippedCalls < 0) throw new IllegalArgumentException("skipped calls should not be negative");
    }
}
