package es.codeurjc.students.trainfyre.trips.application.port.out;

import es.codeurjc.students.trainfyre.trips.domain.ConcurrentTripUpdateException;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.TimetableChanges;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.TripId;

import java.time.Instant;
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

    /** The trips of a map with any of these external ids, on the service days from the first to the last one, both included. */
    List<Trip> findAllBetween(String provider, String mapExternalId, Collection<String> externalIds, LocalDate first, LocalDate last);

    /** The trips of a line, of any day, whose vehicles have been seen at an instant or after it, ordered by their planned departure. */
    List<Trip> findAllSeenSince(String provider, String mapExternalId, String lineExternalId, Instant since);

    /** The trips of a line, of any day, planned to depart at an instant or after it, ordered by their planned departure. */
    List<Trip> findAllDepartingSince(String provider, String mapExternalId, String lineExternalId, Instant since);

    /** Whether any trip of a map, of a service day or of the one before, was planned to have departed by now. */
    boolean hasServiceBegun(String provider, String mapExternalId, LocalDate serviceDate, Instant now);

    /**
     * Saves trips that already exist, all of them or none.
     *
     * @throws ConcurrentTripUpdateException if any of them was changed since it was loaded
     */
    void saveAll(Collection<Trip> trips);

    /**
     * Saves and deletes the trips that change, all of them or none.
     *
     * @throws ConcurrentTripUpdateException if any of them was changed since it was loaded
     */
    void apply(TimetableChanges changes);

    /** The lines and days that have any trip. */
    List<LineDay> findLineDays();

    /** Deletes the trips of a line on a day, and tells how many. */
    int deleteAllOf(LineDay lineDay);
}
