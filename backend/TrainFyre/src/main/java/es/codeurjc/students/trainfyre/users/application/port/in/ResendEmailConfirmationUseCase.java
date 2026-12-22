package es.codeurjc.students.trainfyre.users.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResendEmailConfirmationCommand;

public interface ResendEmailConfirmationUseCase extends UseCase<ResendEmailConfirmationCommand, Void> {
}
