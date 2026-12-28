package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * A trip will not run. The provider may take it back later, with a {@link TripForecast} of the same trip.
 *
 * @throws NullPointerException if {@code tripExternalId} is {@code null}
 * @throws IllegalArgumentException if {@code tripExternalId} is empty or blank
 */
@ValueObject
public record TripCancelled(String tripExternalId) implements TripReport {

    public TripCancelled {
        tripExternalId = ExternalId.of(tripExternalId, "trip external id");
    }
}
