package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * Sends the account of {@code email} a link to choose another password. Anyone may ask for it, without signing in.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@Command
public record RequestPasswordRecoveryCommand(EmailAddress email, ClientAddress client) {

    public RequestPasswordRecoveryCommand {
        Objects.requireNonNull(email, "email should not be null");
        Objects.requireNonNull(client, "client should not be null");
    }
}
