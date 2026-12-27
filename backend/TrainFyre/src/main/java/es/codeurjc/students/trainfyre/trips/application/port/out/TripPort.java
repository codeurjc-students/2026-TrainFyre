package es.codeurjc.students.trainfyre.trips.application.port.out;

import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.TimetableChanges;
import es.codeurjc.students.trainfyre.trips.domain.Trip;

import java.time.LocalDate;
import java.util.List;

public interface TripPort {

    /** The trips of a line on a day, ordered by their planned departure. */
    List<Trip> findAllOf(LineDay lineDay);

    /** Saves and deletes the trips that change, all of them or none. */
    void apply(TimetableChanges changes);

    /** Deletes the trips of the service days before another, and tells how many. */
    int deleteBefore(LocalDate serviceDate);
}
