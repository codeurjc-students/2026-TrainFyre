package es.codeurjc.students.trainfyre.network.application.port.in;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.network.domain.DuplicateLineException;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;

/**
 * Makes the map that a provider identifies with a source match the reported data: it creates the map with its
 * lines if there is none, adds and updates its lines and replaces its metadata if the data differs, and does
 * nothing if it is the same. The lines of the map that the data does not mention are kept. If another report
 * writes the same map at the same time, it reads the map again and applies the data once more.
 *
 * @throws MapAlreadyExistsException if the map is created by another report again after that retry
 * @throws ConcurrentMapUpdateException if the map is changed by another report again after that retry
 * @throws DuplicateLineException if two reported lines have the same external id
 * @throws OutdatedUpdateException if the time of the command is earlier than the last update of the map
 */
public interface UpsertTransportMapUseCase extends UseCase<UpsertTransportMapCommand, UpsertResult> {
}
