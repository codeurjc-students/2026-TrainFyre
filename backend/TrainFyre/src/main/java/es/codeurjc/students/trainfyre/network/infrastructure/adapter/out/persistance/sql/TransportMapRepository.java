package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.lang.NonNull;

import java.util.Optional;
import java.util.UUID;

public interface TransportMapRepository extends JpaRepository<TransportMapEntity, UUID> {
    Optional<TransportMapEntity> findByProviderAndExternalId(@NonNull String provider, @NonNull String externalId);
}