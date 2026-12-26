package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;

/**
 * Lets the session of {@code requester}, who signed in at {@code signedInAt}, go on without asking for the password.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@Command
public record RenewSessionCommand(AuthenticatedUser requester, Instant signedInAt) {
}
