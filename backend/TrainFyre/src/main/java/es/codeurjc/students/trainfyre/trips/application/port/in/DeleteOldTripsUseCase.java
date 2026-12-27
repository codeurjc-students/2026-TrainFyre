package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

import java.time.Instant;

/**
 * Deletes, at the instant given, the trips whose detail is not kept any more, and tells how many.
 */
public interface DeleteOldTripsUseCase extends UseCase<Instant, Integer> {
}
