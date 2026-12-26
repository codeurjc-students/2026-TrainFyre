package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.CreateUserCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank
        @Size(max = UserConstraints.EMAIL_MAX_LENGTH)
        String email,

        @NotBlank
        @Size(min = UserConstraints.PASSWORD_MIN_LENGTH, max = UserConstraints.PASSWORD_MAX_LENGTH)
        String password
) {

    public CreateUserCommand toCommand(ClientAddress client) {
        return new CreateUserCommand(new EmailAddress(email), password, client);
    }

    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + ", password=****]";
    }
}
