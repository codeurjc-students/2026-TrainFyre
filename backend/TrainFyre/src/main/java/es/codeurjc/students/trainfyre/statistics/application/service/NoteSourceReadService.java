package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.NoteSourceReadUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.NoteSourceReadCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.SourceCoveragePort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class NoteSourceReadService implements NoteSourceReadUseCase {

    private final SourceCoveragePort sourceCoveragePort;

    @CommandHandler
    @Override
    public Void execute(NoteSourceReadCommand input) {
        return null;
    }
}
