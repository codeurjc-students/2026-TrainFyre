package es.codeurjc.students.trainfyre.users.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

import java.time.Instant;

/**
 * Deletes, at the instant given, the accounts whose time to confirm their address has run out, and tells how many.
 */
public interface PurgeUnconfirmedUsersUseCase extends UseCase<Instant, Integer> {
}
