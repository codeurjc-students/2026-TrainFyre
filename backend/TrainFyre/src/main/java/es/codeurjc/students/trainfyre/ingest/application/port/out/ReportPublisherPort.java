package es.codeurjc.students.trainfyre.ingest.application.port.out;

import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Makes what the providers report known to the rest of the system.
 */
@SecondaryPort
public interface ReportPublisherPort {

    /**
     * Failures of whoever receives the report are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code report} is {@code null}
     */
    void publishMap(NetworkMapReported report);

    /**
     * Failures of whoever receives the report are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code report} is {@code null}
     */
    void publishTimetable(TimetableReported report);

    /**
     * Failures of whoever receives the report are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code report} is {@code null}
     */
    void publishMapTimetable(MapTimetableReported report);

    /**
     * Failures of whoever receives the report are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code report} is {@code null}
     */
    void publishIncidence(IncidenceReported report);

    /**
     * Failures of whoever receives the report are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code report} is {@code null}
     */
    void publishTrips(TripsReported report);

    /**
     * Failures of whoever receives the report are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code report} is {@code null}
     */
    void publishSourceRead(SourceRead report);
}
