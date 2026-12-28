package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;

/**
 * What a provider expects of a stop of a trip: when the vehicle arrives, which is {@code null} if it does not say it, and
 * whether it goes past without stopping.
 *
 * @throws NullPointerException if {@code stopExternalId} is {@code null}
 * @throws IllegalArgumentException if {@code stopExternalId} is empty or blank
 */
@ValueObject
public record StopForecast(String stopExternalId, Instant arrival, boolean skipped) {

    public StopForecast {
        stopExternalId = ExternalId.of(stopExternalId, "stop external id");
    }
}
