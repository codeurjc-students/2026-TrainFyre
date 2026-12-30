package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.NoteSourceReadingCommand;

/**
 * Notes how the last reading of a source ended.
 */
public interface NoteSourceReadingUseCase extends UseCase<NoteSourceReadingCommand, Void> {
}
