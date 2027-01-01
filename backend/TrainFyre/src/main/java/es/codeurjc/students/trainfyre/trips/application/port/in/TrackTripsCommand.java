package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.util.List;

/**
 * What a provider says of the trips of one of its maps.
 *
 * @param observedAt when it was so
 */
@Command
public record TrackTripsCommand(DataSource map, Instant observedAt, List<ReportedTrip> trips) {
}
