package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeLineServiceDayCommand;

/**
 * Stores the trips of a line on a service day, or replaces the ones it had. A day that is already compacted does not change.
 */
public interface SynchronizeLineServiceDayUseCase extends UseCase<SynchronizeLineServiceDayCommand, Void> {
}
