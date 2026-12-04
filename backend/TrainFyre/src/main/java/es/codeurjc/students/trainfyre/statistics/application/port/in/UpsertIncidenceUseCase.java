package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpsertIncidenceCommand;

public interface UpsertIncidenceUseCase extends UseCase<UpsertIncidenceCommand, UpsertResult> {
}
