package es.codeurjc.students.trainfyre.ingest.application.port.out;

import es.codeurjc.students.trainfyre.ingest.domain.archive.ArchivedFeed;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Keeps the original readings of the providers.
 */
@SecondaryPort
public interface FeedArchivePort {

    void save(FeedReading reading, byte[] content);

    /** The bytes of the last reading of a source as they were saved, or empty if it has none. */
    Optional<byte[]> findLatestContent(FeedSource source);

    /** Every reading that is kept, in no particular order. */
    List<ArchivedFeed> findAll();

    /** Deleting a reading that is not kept does nothing. */
    void deleteAll(Collection<FeedReading> readings);
}
