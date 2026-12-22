package es.codeurjc.students.trainfyre.users.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand;

/** Emails the riders concerned by a version of an incidence and tells how many were emailed. */
public interface NotifyIncidenceUseCase extends UseCase<NotifyIncidenceCommand, Integer> {
}
