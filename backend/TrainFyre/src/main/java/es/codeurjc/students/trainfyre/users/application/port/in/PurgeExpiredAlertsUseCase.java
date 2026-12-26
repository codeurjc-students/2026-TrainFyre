package es.codeurjc.students.trainfyre.users.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

import java.time.Instant;

/**
 * Deletes, at the instant given, the alert subscriptions that have already expired, and tells how many.
 */
public interface PurgeExpiredAlertsUseCase extends UseCase<Instant, Integer> {
}
