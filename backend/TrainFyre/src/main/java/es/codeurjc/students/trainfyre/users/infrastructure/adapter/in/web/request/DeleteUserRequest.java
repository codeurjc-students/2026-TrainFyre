package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.users.application.port.in.command.DeleteUserCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * The password of the account that is going to be deleted.
 */
public record DeleteUserRequest(
        @NotBlank
        @Size(max = UserConstraints.PASSWORD_MAX_LENGTH)
        String currentPassword
) {

    public DeleteUserCommand toCommand(AuthenticatedUser requester, UUID id) {
        return new DeleteUserCommand(requester, id, currentPassword);
    }

    @Override
    public String toString() {
        return "DeleteUserRequest[currentPassword=****]";
    }
}
