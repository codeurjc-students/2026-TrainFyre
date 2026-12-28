package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/** The trip is not going to run. */
@ValueObject
public record Cancellation() implements TripUpdate {
}
