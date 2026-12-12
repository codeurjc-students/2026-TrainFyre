package es.codeurjc.students.trainfyre.network.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;

/**
 * Removes the bounds of the map identified by a {@link MapRef}. A map that has none is left as it is, so the
 * operation is idempotent.
 *
 * @throws MapNotFoundException if no map matches the reference
 * @throws OutdatedUpdateException if {@code now} is earlier than the last update of the map
 */
public interface ClearMapBoundsUseCase extends UseCase<ClearMapBoundsCommand, Void> {
}
