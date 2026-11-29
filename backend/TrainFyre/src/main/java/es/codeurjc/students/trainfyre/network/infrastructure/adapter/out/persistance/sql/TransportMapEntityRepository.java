package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TransportMapEntityRepository extends JpaRepository<TransportMapEntity, UUID> {
}