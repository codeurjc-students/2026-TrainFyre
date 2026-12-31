package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetDeparturesQuery;
import es.codeurjc.students.trainfyre.trips.domain.Departure;

import java.util.List;

/**
 * Returns the next departures of a line from one of its stops, in order. There are none if the line or the stop do not exist, or
 * if the timetable of now is not known: the ones of a later day would look like the next ones.
 */
public interface GetDeparturesUseCase extends UseCase<GetDeparturesQuery, List<Departure>> {
}
