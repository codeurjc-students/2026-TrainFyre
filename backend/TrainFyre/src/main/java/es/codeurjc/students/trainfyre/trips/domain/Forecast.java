package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;

/**
 * What the provider expects of a trip that is going to run: its next stops and the ones that it skips.
 *
 * @throws NullPointerException if {@code stops} is {@code null}
 */
@ValueObject
public record Forecast(List<StopForecast> stops) implements TripUpdate {

    public Forecast {
        stops = List.copyOf(stops);
    }
}
