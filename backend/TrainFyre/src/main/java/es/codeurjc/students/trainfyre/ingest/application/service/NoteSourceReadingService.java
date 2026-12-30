package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.NoteSourceReadingUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.NoteSourceReadingCommand;
import es.codeurjc.students.trainfyre.ingest.application.port.out.SourceStatusPort;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class NoteSourceReadingService implements NoteSourceReadingUseCase {

    private final SourceStatusPort sourceStatusPort;

    @CommandHandler
    @Override
    public Void execute(NoteSourceReadingCommand input) {
        SourceStatus status = sourceStatusPort.findBySource(input.source()).orElseGet(() -> SourceStatus.of(input.source()));
        status.note(input.reading());
        sourceStatusPort.save(status);

        return null;
    }
}
