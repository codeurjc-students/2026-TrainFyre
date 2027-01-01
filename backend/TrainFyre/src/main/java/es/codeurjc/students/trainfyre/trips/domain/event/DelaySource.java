package es.codeurjc.students.trainfyre.trips.domain.event;

import org.jmolecules.ddd.annotation.ValueObject;

/** Where a delay comes from: what the provider expects, or what was measured. */
@ValueObject
public enum DelaySource {
    FORECAST, MEASURED
}
