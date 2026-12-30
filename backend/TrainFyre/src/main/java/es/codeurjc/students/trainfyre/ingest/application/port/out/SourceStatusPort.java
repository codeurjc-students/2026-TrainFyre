package es.codeurjc.students.trainfyre.ingest.application.port.out;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.List;
import java.util.Optional;

@SecondaryPort
public interface SourceStatusPort {

    Optional<SourceStatus> findBySource(FeedSource source);

    /** The status of every source that has been read, in no particular order. */
    List<SourceStatus> findAll();

    void save(SourceStatus status);
}
