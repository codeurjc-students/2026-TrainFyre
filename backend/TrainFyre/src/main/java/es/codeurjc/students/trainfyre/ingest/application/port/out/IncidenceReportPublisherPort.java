package es.codeurjc.students.trainfyre.ingest.application.port.out;

import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Makes a reported incidence known to the rest of the system.
 */
@SecondaryPort
public interface IncidenceReportPublisherPort {

    /**
     * Failures of whoever receives the report are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code report} is {@code null}
     */
    void publish(IncidenceReported report);
}
