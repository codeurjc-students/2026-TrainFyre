package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;

/**
 * Registers an incidence that a data provider reports, so the modules interested in incidences can act on it.
 * Any source can use it, whether it polls a feed or receives pushes.
 *
 * @throws NullPointerException if the report is {@code null}
 */
public interface ReportIncidenceUseCase extends UseCase<IncidenceReported, Void> {
}
