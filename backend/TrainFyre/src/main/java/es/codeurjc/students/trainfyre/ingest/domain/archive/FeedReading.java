package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.Objects;

/**
 * One reading of a source, named by when it was read.
 *
 * @throws NullPointerException if any argument is {@code null}
 */
@ValueObject
public record FeedReading(FeedSource source, Instant readAt) {

    public FeedReading {
        Objects.requireNonNull(source, "source should not be null");
        Objects.requireNonNull(readAt, "readAt should not be null");
    }
}
