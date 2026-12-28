package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;
import java.util.Objects;

/**
 * What a provider expects of the next stops of a trip, in their order. It may be only the next one, or none, and it also says
 * that the trip is not cancelled. The list is copied.
 *
 * @throws NullPointerException if any value, or any stop, is {@code null}
 * @throws IllegalArgumentException if {@code tripExternalId} is empty or blank
 */
@ValueObject
public record TripForecast(String tripExternalId, List<StopForecast> stops) implements TripReport {

    public TripForecast {
        tripExternalId = ExternalId.of(tripExternalId, "trip external id");
        stops = List.copyOf(Objects.requireNonNull(stops, "stops should not be null"));
    }
}
