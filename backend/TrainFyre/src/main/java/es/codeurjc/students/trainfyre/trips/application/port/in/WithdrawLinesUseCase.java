package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

/** Empties the days of the lines of a map that its new timetable does not have any more. */
public interface WithdrawLinesUseCase extends UseCase<WithdrawLinesCommand, Void> {
}
