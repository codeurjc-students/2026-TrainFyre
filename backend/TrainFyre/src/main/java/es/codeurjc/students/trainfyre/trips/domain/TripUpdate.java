package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/** Something new that a provider says of a trip. */
@ValueObject
public sealed interface TripUpdate permits Sighting, Forecast, Cancellation {
}
