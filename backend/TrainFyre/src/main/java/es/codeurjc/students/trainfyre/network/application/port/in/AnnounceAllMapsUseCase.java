package es.codeurjc.students.trainfyre.network.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.AnnounceAllMapsCommand;

/**
 * Announces every stored map, each with its lines, so modules that keep a copy of what the network knows can
 * build it from what already exists. The result is how many maps were announced.
 */
public interface AnnounceAllMapsUseCase extends UseCase<AnnounceAllMapsCommand, Integer> {
}
