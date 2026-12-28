package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import es.codeurjc.students.trainfyre.statistics.application.port.in.NoteSourceReadUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.NoteSourceReadCommand;
import es.codeurjc.students.trainfyre.statistics.domain.SourceKind;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** The kinds are translated by name: both modules must keep the same constants. */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class SourceReadListener {

    private final NoteSourceReadUseCase noteSourceReadUseCase;

    @EventListener
    public void onSourceRead(SourceRead event) {
        noteSourceReadUseCase.execute(
                new NoteSourceReadCommand(event.provider(), SourceKind.valueOf(event.kind().name()), event.readAt()));
    }
}
