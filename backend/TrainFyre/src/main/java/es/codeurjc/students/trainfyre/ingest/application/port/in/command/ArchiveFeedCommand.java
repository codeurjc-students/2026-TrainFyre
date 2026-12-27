package es.codeurjc.students.trainfyre.ingest.application.port.in.command;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import lombok.Getter;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * A reading and its bytes, as the provider sent them. It is not a record because two arrays with the same bytes are not
 * equal, and a record would promise that they are.
 */
@Command
@Getter
public final class ArchiveFeedCommand {

    private final FeedReading reading;
    private final byte[] content;

    /**
     * @throws NullPointerException if any argument is {@code null}
     */
    public ArchiveFeedCommand(FeedReading reading, byte[] content) {
        this.reading = Objects.requireNonNull(reading, "reading should not be null");
        this.content = Objects.requireNonNull(content, "content should not be null");
    }
}
