package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * Sends the account of {@code email} a link to choose another password. Anyone may ask for it, without signing in.
 *
 * @throws NullPointerException if {@code email} is {@code null}
 */
@Command
public record RequestPasswordRecoveryCommand(EmailAddress email) {

    public RequestPasswordRecoveryCommand {
        Objects.requireNonNull(email, "email should not be null");
    }
}
