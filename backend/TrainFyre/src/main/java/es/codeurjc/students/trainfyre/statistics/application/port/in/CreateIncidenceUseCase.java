package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;
import es.codeurjc.students.trainfyre.common.UseCase;

import java.util.UUID;

/**
 * @throws es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException if another incidence
 *         of the same provider has the external id
 */
public interface CreateIncidenceUseCase extends UseCase<CreateIncidenceCommand, UUID>{}
