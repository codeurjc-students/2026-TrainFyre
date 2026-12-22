package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.architecture.cqrs.Command;

/**
 * The administrator account the system must have.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if the password has fewer than {@value #PASSWORD_MIN_LENGTH} characters
 */
@Command
public record EnsureAdminAccountCommand(EmailAddress email, String password) {

    private static final int PASSWORD_MIN_LENGTH = 12;
}
