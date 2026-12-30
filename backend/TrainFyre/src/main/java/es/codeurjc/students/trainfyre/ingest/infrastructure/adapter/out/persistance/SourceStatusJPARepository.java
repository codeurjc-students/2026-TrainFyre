package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.persistance;

import es.codeurjc.students.trainfyre.ingest.application.port.out.SourceStatusPort;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@SecondaryAdapter
@AllArgsConstructor
public class SourceStatusJPARepository implements SourceStatusPort {

    private final SpringDataSourceStatusRepository repository;

    @Override
    public Optional<SourceStatus> findBySource(FeedSource source) {
        Objects.requireNonNull(source, "source should not be null");
        return repository.findById(SourceStatusEntityId.of(source)).map(SourceStatusEntity::toDomain);
    }

    @Override
    public List<SourceStatus> findAll() {
        return repository.findAll().stream().map(SourceStatusEntity::toDomain).toList();
    }

    @Override
    public void save(SourceStatus status) {
        Objects.requireNonNull(status, "status should not be null");
        repository.save(new SourceStatusEntity(status));
    }
}
