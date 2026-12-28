package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.Objects;

/**
 * What the provider expects at a stop.
 *
 * @param arrival when the vehicle should arrive, or {@code null} if the provider does not say it
 * @param skipped whether the vehicle is not going to stop there
 * @throws NullPointerException if the stop is {@code null}
 */
@ValueObject
public record StopForecast(String stopExternalId, Instant arrival, boolean skipped) {

    public StopForecast {
        Objects.requireNonNull(stopExternalId, "stop external id should not be null");
    }
}
