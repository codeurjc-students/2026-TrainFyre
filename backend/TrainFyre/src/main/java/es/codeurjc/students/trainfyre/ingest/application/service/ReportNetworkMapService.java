package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.NetworkMapReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@AllArgsConstructor
public class ReportNetworkMapService implements ReportNetworkMapUseCase {

    private final NetworkMapReportPublisherPort publisher;

    @CommandHandler
    @Override
    public Void execute(NetworkMapReported input) {
        Objects.requireNonNull(input, "network map report should not be null");

        publisher.publish(input);

        return null;
    }
}
