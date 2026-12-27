package es.codeurjc.students.trainfyre.trips.application.port.out;

import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.TimetableChanges;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.TripId;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface TripPort {

    /** The trips of a line on a day, ordered by their planned departure. */
    List<Trip> findAllOf(LineDay lineDay);

    /**
     * Which of these trips are stored on the same day of the same map, but in another line. A provider can move a trip
     * to another line, and there is only one trip with each id.
     */
    Set<TripId> findIdsInOtherLines(LineDay lineDay, Collection<TripId> ids);

    /** Saves and deletes the trips that change, all of them or none. */
    void apply(TimetableChanges changes);

    /** Deletes the trips of the service days before another, and tells how many. */
    int deleteBefore(LocalDate serviceDate);
}
