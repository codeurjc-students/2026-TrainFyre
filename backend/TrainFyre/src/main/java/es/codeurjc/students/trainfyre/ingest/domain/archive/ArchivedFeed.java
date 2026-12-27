package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A reading that is kept, with the bytes that it takes in the storage.
 *
 * @throws NullPointerException if {@code reading} is {@code null}
 * @throws IllegalArgumentException if {@code size} is negative
 */
@ValueObject
public record ArchivedFeed(FeedReading reading, long size) {

    public ArchivedFeed {
        Objects.requireNonNull(reading, "reading should not be null");
        if (size < 0) throw new IllegalArgumentException("size should not be negative");
    }
}
