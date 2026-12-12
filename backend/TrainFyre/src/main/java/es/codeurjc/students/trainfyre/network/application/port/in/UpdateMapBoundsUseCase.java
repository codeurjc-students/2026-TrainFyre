package es.codeurjc.students.trainfyre.network.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;

/**
 * Gives the bounds to the map identified by a {@link MapRef}, or replaces the ones it has, and sets the
 * instant of the command as its last update.
 *
 * @throws MapNotFoundException if no map matches the reference
 * @throws OutdatedUpdateException if {@code now} is earlier than the last update of the map
 */
public interface UpdateMapBoundsUseCase extends UseCase<UpdateMapBoundsCommand, Void> {
}
