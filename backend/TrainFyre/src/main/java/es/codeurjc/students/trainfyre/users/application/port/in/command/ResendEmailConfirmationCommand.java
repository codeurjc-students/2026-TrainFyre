package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;
import java.util.UUID;

/**
 * Sends again the confirmation link of the address the account {@code id} waits for.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@Command
public record ResendEmailConfirmationCommand(AuthenticatedUser requester, UUID id, ClientAddress client) {

    public ResendEmailConfirmationCommand {
        Objects.requireNonNull(requester, "requester should not be null");
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(client, "client should not be null");
    }
}
