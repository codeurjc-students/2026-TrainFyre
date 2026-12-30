package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * A trip of a line on a service day: how it was planned, how it went and the highest severity of the incidences that affect it.
 *
 * @param departure when it should leave its first stop
 * @param arrival when it should arrive at its last stop
 * @param skippedCalls the stops where it did not stop
 * @param finalDelay how late it was at the end, negative if it was early, or {@code null} if it is not known
 * @param forecastDelay whether the final delay is the last one that the provider expected, because nobody saw the arrival
 * @param affectedBy {@code null} if no incidence affects it
 * @throws NullPointerException if the id, the departure or the arrival is {@code null}
 * @throws IllegalArgumentException if the id is blank, the arrival is before the departure or {@code skippedCalls} is negative
 */
@ValueObject
public record ServedTrip(String tripExternalId, Instant departure, Instant arrival, boolean cancelled, int skippedCalls,
                         Duration finalDelay, boolean forecastDelay, Severity affectedBy) {

    public ServedTrip {
        Objects.requireNonNull(tripExternalId, "trip external id should not be null");
        if (tripExternalId.isBlank()) throw new IllegalArgumentException("trip external id should not be blank");
        Objects.requireNonNull(departure, "departure should not be null");
        Objects.requireNonNull(arrival, "arrival should not be null");
        if (arrival.isBefore(departure)) throw new IllegalArgumentException("arrival should not be before the departure");
        if (skippedCalls < 0) throw new IllegalArgumentException("skipped calls should not be negative");
    }

    /** A trip whose incidences have not been assessed yet. */
    public static ServedTrip of(String tripExternalId, Instant departure, Instant arrival, boolean cancelled, int skippedCalls,
                                Duration finalDelay, boolean forecastDelay) {
        return new ServedTrip(tripExternalId, departure, arrival, cancelled, skippedCalls, finalDelay, forecastDelay, null);
    }

    /** The same trip with another severity, or with none if it is {@code null}. */
    public ServedTrip affectedBy(Severity severity) {
        return new ServedTrip(tripExternalId, departure, arrival, cancelled, skippedCalls, finalDelay, forecastDelay, severity);
    }
}
