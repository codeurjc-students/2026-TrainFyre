package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.trips.domain.Departure;
import es.codeurjc.students.trainfyre.trips.domain.DepartureStatus;

import java.time.Instant;
import java.util.List;

/**
 * When a trip leaves a stop.
 *
 * @param stopExternalIds all its stops, in order
 * @param stop the position in {@code stopExternalIds} of the one that it leaves
 * @param expectedAt never before {@code plannedAt}
 */
public record DepartureResponse(
        String tripExternalId, List<String> stopExternalIds, int stop, Instant plannedAt, Instant expectedAt, DepartureStatus status) {

    public static DepartureResponse from(Departure departure) {
        return new DepartureResponse(departure.trip().tripExternalId(), departure.stopExternalIds(), departure.position(),
                departure.plannedAt(), departure.expectedAt(), departure.status());
    }
}
