package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

import java.time.Instant;

/**
 * Tells the other modules how the trips of every stored day went until now, and then deletes the days whose detail is not kept
 * any more. The trips whose detail is not worth keeping are deleted as soon as the day of their map is over. It returns how
 * many trips were deleted.
 */
public interface CloseServiceDaysUseCase extends UseCase<Instant, Integer> {
}
