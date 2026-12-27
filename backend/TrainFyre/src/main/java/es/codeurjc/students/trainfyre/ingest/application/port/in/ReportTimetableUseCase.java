package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;

/**
 * Registers the trips of a line on a day that a data provider reports, so the modules interested in them can act on it. Any
 * source can use it, whether it reads a file or receives pushes.
 *
 * @throws NullPointerException if the report is {@code null}
 */
public interface ReportTimetableUseCase extends UseCase<TimetableReported, Void> {
}
