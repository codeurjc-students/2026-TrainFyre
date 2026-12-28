package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.NoteSourceReadCommand;

/** Notes the hour in which a source answered well, to know later which hours have data. */
public interface NoteSourceReadUseCase extends UseCase<NoteSourceReadCommand, Void> {
}
