package es.codeurjc.students.trainfyre.trips.application.port.in;

import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.util.List;

/**
 * What a provider says of the trips of one of its maps.
 *
 * @param observedAt when it was so
 */
@Command
public record TrackTripsCommand(String provider, String mapExternalId, Instant observedAt, List<ReportedTrip> trips) {
}
