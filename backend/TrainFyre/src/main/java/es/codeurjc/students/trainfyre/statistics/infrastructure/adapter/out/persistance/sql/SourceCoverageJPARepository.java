package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.application.port.out.SourceCoveragePort;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverage;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverageId;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;

import java.util.Objects;
import java.util.Optional;

@Repository
@SecondaryAdapter
@AllArgsConstructor
public class SourceCoverageJPARepository implements SourceCoveragePort {

    private final SpringDataSourceCoverageRepository repository;

    @Override
    public Optional<SourceCoverage> findById(SourceCoverageId id) {
        Objects.requireNonNull(id, "id should not be null");

        return repository.findById(SourceCoverageEntityId.of(id)).map(SourceCoverageEntity::toDomain);
    }

    @Override
    public void save(SourceCoverage coverage) {
        Objects.requireNonNull(coverage, "coverage should not be null");

        repository.save(new SourceCoverageEntity(coverage));
    }
}
