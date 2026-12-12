package es.codeurjc.students.trainfyre.network.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearMapBoundsCommand;

public interface ClearMapBoundsUseCase extends UseCase<ClearMapBoundsCommand, Void> {
}
