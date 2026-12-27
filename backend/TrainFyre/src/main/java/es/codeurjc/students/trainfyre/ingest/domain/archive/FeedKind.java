package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * What a reading that is kept says. The notices are not here because their incidences are already stored.
 */
@ValueObject
public enum FeedKind {

    /** The whole timetable of a provider: it is valid until another one replaces it. */
    TIMETABLE,

    /** Where the vehicles are at an instant. */
    VEHICLE_POSITIONS,

    /** When the vehicles are expected at their stops, as it was known at an instant. */
    TRIP_UPDATES
}
