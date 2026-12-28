package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/** Where a delay comes from: what the provider expects at the next stop, or what was measured at the last one. */
@ValueObject
public enum DelaySource {
    FORECAST, MEASURED
}
