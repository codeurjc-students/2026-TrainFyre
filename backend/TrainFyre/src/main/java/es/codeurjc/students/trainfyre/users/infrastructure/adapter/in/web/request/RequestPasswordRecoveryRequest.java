package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RequestPasswordRecoveryCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The address of whoever has forgotten the password.
 */
public record RequestPasswordRecoveryRequest(@NotBlank @Size(max = UserConstraints.EMAIL_MAX_LENGTH) String email) {

    public RequestPasswordRecoveryCommand toCommand(ClientAddress client) {
        return new RequestPasswordRecoveryCommand(new EmailAddress(email), client);
    }
}
