package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetRunningTripsQuery;
import es.codeurjc.students.trainfyre.trips.domain.Trip;

import java.util.List;

/**
 * Returns the trips of a line whose vehicles are on their way, ordered by their planned departure. There are none if the line does
 * not exist or its provider does not tell where its vehicles are.
 */
public interface GetRunningTripsUseCase extends UseCase<GetRunningTripsQuery, List<Trip>> {
}
