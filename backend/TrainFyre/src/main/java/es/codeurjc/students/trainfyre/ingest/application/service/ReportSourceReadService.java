package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportSourceReadUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@AllArgsConstructor
public class ReportSourceReadService implements ReportSourceReadUseCase {

    private final ReportPublisherPort publisher;

    @CommandHandler
    @Override
    public Void execute(SourceRead input) {
        Objects.requireNonNull(input, "source report should not be null");

        publisher.publishSourceRead(input);

        return null;
    }
}
