package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.s3;

import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import es.codeurjc.students.trainfyre.ingest.domain.archive.ArchivedFeed;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Keeps each reading compressed in the storage of the avatars, with a key that says everything about it:
 * {@code feeds/<provider>/<kind>/<UTC date>/<UTC time>.gz}. The keys of a source are in order of time, to the second.
 */
@Component
@SecondaryAdapter
@AllArgsConstructor
public class S3FeedArchiveAdapter implements FeedArchivePort {

    private final S3Client s3Client;
    private final FeedArchiveProperties properties;

    @Override
    public void save(FeedReading reading, byte[] content) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Optional<byte[]> findLatestContent(FeedSource source) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public List<ArchivedFeed> findAll() {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public void deleteAll(Collection<FeedReading> readings) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
