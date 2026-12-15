package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.DeleteIncidenceCommand;

/**
 * Does nothing if no incidence has the id.
 */
public interface DeleteIncidenceUseCase extends UseCase<DeleteIncidenceCommand, Void> { }
