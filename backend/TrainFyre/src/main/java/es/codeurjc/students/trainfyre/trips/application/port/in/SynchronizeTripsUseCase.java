package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

/**
 * Brings the trips of a line on a day up to date with a new timetable, and tells the other modules how the day is.
 */
public interface SynchronizeTripsUseCase extends UseCase<SynchronizeTripsCommand, Void> {
}
