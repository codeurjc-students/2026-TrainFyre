package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.application.port.in.command.ResetPasswordCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The token of a recovery link and the password chosen in the page it leads to.
 */
public record ResetPasswordRequest(
        @NotBlank
        @Size(max = UserConstraints.TOKEN_MAX_LENGTH)
        String token,

        @NotBlank
        @Size(min = UserConstraints.PASSWORD_MIN_LENGTH, max = UserConstraints.PASSWORD_MAX_LENGTH)
        String password
) {

    public ResetPasswordCommand toCommand() {
        return new ResetPasswordCommand(token, password);
    }

    @Override
    public String toString() {
        return "ResetPasswordRequest[token=****, password=****]";
    }
}
