package es.codeurjc.students.trainfyre.ingest.application.port.in.command;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceReading;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

@Command
public record NoteSourceReadingCommand(FeedSource source, SourceReading reading) {

    public NoteSourceReadingCommand {
        Objects.requireNonNull(source, "source should not be null");
        Objects.requireNonNull(reading, "reading should not be null");
    }
}
