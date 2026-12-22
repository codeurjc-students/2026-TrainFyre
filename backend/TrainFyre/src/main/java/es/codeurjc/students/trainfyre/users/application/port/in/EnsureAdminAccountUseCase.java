package es.codeurjc.students.trainfyre.users.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.EnsureAdminAccountCommand;

/**
 * Creates the administrator account if no account has its email, and tells whether it was created. An account that
 * already exists is left as it is, with its own password and roles.
 */
public interface EnsureAdminAccountUseCase extends UseCase<EnsureAdminAccountCommand, Boolean> {
}
