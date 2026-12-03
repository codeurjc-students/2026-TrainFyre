package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpdateIncidenceCommand;

/**
 * Applies the changes of the command that are not {@code null} to the incidence; what is not changed stays as it is.
 *
 * @throws java.util.NoSuchElementException if no incidence has the id
 * @throws IllegalArgumentException if a change gives a duration to an informational incidence
 */
public interface UpdateIncidenceUseCase extends UseCase<UpdateIncidenceCommand, Void> {
}
