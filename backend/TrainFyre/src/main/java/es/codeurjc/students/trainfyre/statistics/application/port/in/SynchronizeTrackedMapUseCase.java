package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeTrackedMapCommand;

public interface SynchronizeTrackedMapUseCase extends UseCase<SynchronizeTrackedMapCommand, Void> { }
