package es.codeurjc.students.trainfyre.network.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearLineGeometryCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.LineNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;

/**
 * Removes the geometry of the line identified by a {@link LineRef} in the map identified by a {@link MapRef}.
 * A line that has none is left as it is, so the operation is idempotent.
 *
 * @throws MapNotFoundException if no map matches the reference
 * @throws LineNotFoundException if the map has no line matching the reference
 * @throws OutdatedUpdateException if {@code now} is earlier than the last update of the map
 */
public interface ClearLineGeometryUseCase extends UseCase<ClearLineGeometryCommand, Void> {
}
