package es.codeurjc.students.trainfyre.ingest.application.port.out;

import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;

public interface IncidenceReportPublisherPort {

    void publishIncidence(IncidenceReported incidenceReported);

}
