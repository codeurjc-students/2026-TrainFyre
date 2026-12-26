package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.application.port.in.command.ResetPasswordCommand;

/**
 * The token of a recovery link and the password chosen in the page it leads to.
 */
public record ResetPasswordRequest(String token, String password) {

    public ResetPasswordCommand toCommand() {
        return new ResetPasswordCommand(token, password);
    }
}
