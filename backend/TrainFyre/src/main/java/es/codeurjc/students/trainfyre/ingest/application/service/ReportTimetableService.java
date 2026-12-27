package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@AllArgsConstructor
public class ReportTimetableService implements ReportTimetableUseCase {

    private final ReportPublisherPort publisher;

    @CommandHandler
    @Override
    public Void execute(TimetableReported input) {
        Objects.requireNonNull(input, "timetable report should not be null");

        publisher.publishTimetable(input);

        return null;
    }
}
