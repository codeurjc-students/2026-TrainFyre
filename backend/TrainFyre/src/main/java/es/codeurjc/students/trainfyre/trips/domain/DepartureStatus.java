package es.codeurjc.students.trainfyre.trips.domain;

/** How sure a departure is. */
public enum DepartureStatus {
    /** Its vehicle is being seen, and it is known how late it is. */
    EXPECTED,
    /** Only the timetable says it. */
    SCHEDULED,
    /** It should be on its way and nobody has seen it, although others of its line have been. */
    UNCONFIRMED,
    CANCELLED
}
