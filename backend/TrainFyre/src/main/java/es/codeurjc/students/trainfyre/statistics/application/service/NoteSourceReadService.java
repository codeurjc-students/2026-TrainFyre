package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.NoteSourceReadUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.NoteSourceReadCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.SourceCoveragePort;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverage;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverageId;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
@AllArgsConstructor
public class NoteSourceReadService implements NoteSourceReadUseCase {

    private final SourceCoveragePort sourceCoveragePort;

    @CommandHandler
    @Override
    public Void execute(NoteSourceReadCommand input) {
        LocalDate date = LocalDate.ofInstant(input.readAt(), ZoneOffset.UTC);
        SourceCoverageId id = new SourceCoverageId(input.provider(), input.kind(), date);
        SourceCoverage coverage = sourceCoveragePort.findById(id).orElseGet(() -> SourceCoverage.of(id));

        if (coverage.noteReading(input.readAt())) sourceCoveragePort.save(coverage);

        return null;
    }
}
