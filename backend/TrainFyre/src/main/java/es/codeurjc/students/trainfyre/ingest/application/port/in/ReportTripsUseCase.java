package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;

/**
 * Registers what a data provider says of the trips that are running, so the modules interested in them can act on it.
 *
 * @throws NullPointerException if the report is {@code null}
 */
public interface ReportTripsUseCase extends UseCase<TripsReported, Void> {
}
