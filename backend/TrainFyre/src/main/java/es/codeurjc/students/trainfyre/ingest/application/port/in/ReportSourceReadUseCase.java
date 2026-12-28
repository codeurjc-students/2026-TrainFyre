package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;

/**
 * Registers that a source of a data provider has answered well, so the modules interested in it can act on it.
 *
 * @throws NullPointerException if the report is {@code null}
 */
public interface ReportSourceReadUseCase extends UseCase<SourceRead, Void> {
}
