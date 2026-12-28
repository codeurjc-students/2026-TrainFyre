package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

/** Follows the trips that are running with what their provider says of them. */
public interface TrackTripsUseCase extends UseCase<TrackTripsCommand, Void> {
}
