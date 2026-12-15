package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;

/**
 * Registers a map with all its lines that a data provider reports, so the modules interested in maps can act on it.
 * Any source can use it, whether it reads a file or receives pushes.
 *
 * @throws NullPointerException if the report is {@code null}
 */
public interface ReportNetworkMapUseCase extends UseCase<NetworkMapReported, Void> {
}
