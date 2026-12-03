package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.IncidenceReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@AllArgsConstructor
public class ReportIncidenceService implements ReportIncidenceUseCase {

    private final IncidenceReportPublisherPort publisher;

    @Override
    public Void execute(IncidenceReported input) {

        Objects.requireNonNull(input);

        publisher.publishIncidence(input);

        return null;
    }
}
