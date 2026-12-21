package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.application.port.in.command.ConfirmEmailCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The token of a confirmation link, as the confirmation page sends it.
 */
public record ConfirmEmailRequest(
        @NotBlank
        @Size(max = UserConstraints.TOKEN_MAX_LENGTH)
        String token
) {

    public ConfirmEmailCommand toCommand() {
        return new ConfirmEmailCommand(token);
    }

    @Override
    public String toString() {
        return "ConfirmEmailRequest[token=****]";
    }
}
