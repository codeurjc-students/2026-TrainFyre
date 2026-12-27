package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.DeleteIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;

/**
 * Deletes an incidence or, if it comes from a provider, dismisses it, because its next report would create it again.
 * Does nothing if no incidence has the id or it is already dismissed.
 *
 * @throws ConcurrentIncidenceUpdateException if a report changes the incidence at the same time, twice in a row
 */
public interface DeleteIncidenceUseCase extends UseCase<DeleteIncidenceCommand, Void> { }
