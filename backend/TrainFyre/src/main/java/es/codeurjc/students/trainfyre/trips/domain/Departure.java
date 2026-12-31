package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.List;

/**
 * The next time that a trip leaves a stop.
 *
 * @param stopExternalIds all the stops of the trip, in order
 * @param position the one of the stop in {@code stopExternalIds}
 * @param expectedAt when it is expected to leave, never before {@code plannedAt}
 */
@ValueObject
public record Departure(
        TripId trip, List<String> stopExternalIds, int position, Instant plannedAt, Instant expectedAt, DepartureStatus status) {

    public String destination() {
        return stopExternalIds.getLast();
    }

    public boolean isCancelled() {
        return status == DepartureStatus.CANCELLED;
    }

    Departure unconfirmed() {
        return new Departure(trip, stopExternalIds, position, plannedAt, expectedAt, DepartureStatus.UNCONFIRMED);
    }
}
