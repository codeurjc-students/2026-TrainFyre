package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RequestPasswordRecoveryCommand;

/**
 * The address of whoever has forgotten the password.
 */
public record RequestPasswordRecoveryRequest(String email) {

    public RequestPasswordRecoveryCommand toCommand() {
        return new RequestPasswordRecoveryCommand(new EmailAddress(email));
    }
}
