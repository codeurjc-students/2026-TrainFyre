package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * The administrator account the system must have.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if the password has fewer than 12 characters
 */
@Command
public record EnsureAdminAccountCommand(EmailAddress email, String password) {

    private static final int PASSWORD_MIN_LENGTH = 12;

    public EnsureAdminAccountCommand {
        Objects.requireNonNull(email, "email should not be null");
        Objects.requireNonNull(password, "password should not be null");
        if (password.length() < PASSWORD_MIN_LENGTH) {
            throw new IllegalArgumentException("the administrator password should have at least " + PASSWORD_MIN_LENGTH + " characters");
        }
    }

    @Override
    public String toString() {
        return "EnsureAdminAccountCommand[email=" + email.value() + ", password=****]";
    }
}
