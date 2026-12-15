package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpsertIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;

/**
 * Makes the incidence that a provider identifies with an external id match the reported data: it creates the
 * incidence if there is none, updates it if the data differs and does nothing if it is the same. If another
 * report writes the same incidence at the same time, it reads the incidence again and applies the data once
 * more.
 *
 * @throws IncidenceAlreadyExistsException if the incidence is created by another report again after that retry
 * @throws ConcurrentIncidenceUpdateException if the incidence is changed by another report again after that retry
 * @throws IllegalArgumentException if the data gives a duration to an informational incidence
 */
public interface UpsertIncidenceUseCase extends UseCase<UpsertIncidenceCommand, UpsertResult> {
}
