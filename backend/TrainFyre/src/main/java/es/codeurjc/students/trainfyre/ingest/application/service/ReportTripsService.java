package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTripsUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@AllArgsConstructor
public class ReportTripsService implements ReportTripsUseCase {

    private final ReportPublisherPort publisher;

    @CommandHandler
    @Override
    public Void execute(TripsReported input) {
        Objects.requireNonNull(input, "trip report should not be null");

        publisher.publishTrips(input);

        return null;
    }
}
