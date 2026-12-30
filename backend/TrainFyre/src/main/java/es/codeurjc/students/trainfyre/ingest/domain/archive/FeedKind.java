package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * What a source of a provider says.
 */
@ValueObject
public enum FeedKind {

    /** The notices of the provider. Their readings are not kept, because their incidences are already stored. */
    ALERTS,

    /** The maps and the whole timetable of a provider: they are valid until others replace them. */
    TIMETABLE,

    /** Where the vehicles are at an instant. */
    VEHICLE_POSITIONS,

    /** When the vehicles are expected at their stops, as it was known at an instant. */
    TRIP_UPDATES
}
