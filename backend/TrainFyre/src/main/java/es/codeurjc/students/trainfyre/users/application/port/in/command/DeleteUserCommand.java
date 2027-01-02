package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;
import java.util.UUID;

/**
 * Deletes the account {@code id}. It cannot be undone, so an open session is not enough: it needs the {@code currentPassword}.
 *
 * @throws NullPointerException if any of them is {@code null}
 */
@Command
public record DeleteUserCommand(AuthenticatedUser requester, UUID id, String currentPassword) {

    public DeleteUserCommand {
        Objects.requireNonNull(requester, "requester should not be null");
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(currentPassword, "currentPassword should not be null");
    }

    @Override
    public String toString() {
        return "DeleteUserCommand[requester=" + requester + ", id=" + id + ", currentPassword=****]";
    }
}
