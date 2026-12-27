package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;

/**
 * Keeps a reading as the provider sent it, unless it is the same as the last one of its source. Whoever reads the source
 * should only archive what it could understand, because the last timetable that is kept is taken for the current one.
 */
public interface ArchiveFeedUseCase extends UseCase<ArchiveFeedCommand, Void> {
}
