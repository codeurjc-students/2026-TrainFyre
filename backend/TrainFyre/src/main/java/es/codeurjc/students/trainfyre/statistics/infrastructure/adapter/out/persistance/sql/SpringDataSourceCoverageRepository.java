package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSourceCoverageRepository extends JpaRepository<SourceCoverageEntity, SourceCoverageEntityId> {
}
