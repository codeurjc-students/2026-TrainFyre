package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportMapTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@AllArgsConstructor
public class ReportMapTimetableService implements ReportMapTimetableUseCase {

    private final ReportPublisherPort publisher;

    @CommandHandler
    @Override
    public Void execute(MapTimetableReported input) {
        Objects.requireNonNull(input, "timetable report should not be null");

        publisher.publishMapTimetable(input);

        return null;
    }
}
