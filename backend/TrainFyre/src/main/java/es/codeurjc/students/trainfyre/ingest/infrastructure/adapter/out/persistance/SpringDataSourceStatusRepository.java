package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.persistance;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSourceStatusRepository extends JpaRepository<SourceStatusEntity, SourceStatusEntityId> {
}
