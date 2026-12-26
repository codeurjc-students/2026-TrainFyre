package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.LoginCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = UserConstraints.EMAIL_MAX_LENGTH) String email,
        @NotBlank @Size(max = UserConstraints.PASSWORD_MAX_LENGTH) String password
) {

    public LoginCommand toCommand(ClientAddress client) {
        return new LoginCommand(new EmailAddress(email), password, client);
    }

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=****]";
    }
}
