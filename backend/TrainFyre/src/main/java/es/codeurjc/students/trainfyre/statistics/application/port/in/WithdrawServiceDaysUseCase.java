package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.WithdrawServiceDaysCommand;

/** Empties the days of the lines of a map that its new timetable does not have any more. */
public interface WithdrawServiceDaysUseCase extends UseCase<WithdrawServiceDaysCommand, Void> {
}
