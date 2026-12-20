package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps the tracked maps in the relational database, one row per map.
 */
@AllArgsConstructor
@SecondaryAdapter
@Repository
public class TrackedMapJPARepository implements TrackedMapPort {

    private final SpringDataTrackedMapRepository repository;

    @Override
    public void save(TrackedMap map) {
        Objects.requireNonNull(map, "map should not be null");

        repository.saveAndFlush(new TrackedMapEntity(map));
    }

    @Override
    public Optional<TrackedMap> findById(UUID mapId) {
        Objects.requireNonNull(mapId, "map id should not be null");

        return repository.findById(mapId).map(TrackedMapEntity::toDomain);
    }

    @Override
    public Optional<TrackedMap> findActiveBySource(String provider, String externalId) {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(externalId, "external id should not be null");

        return repository.findByProviderAndExternalIdAndActiveTrue(provider, externalId).map(TrackedMapEntity::toDomain);
    }

    @Override
    public List<TrackedMap> findAllActive() {
        return repository.findAllByActiveTrue().stream().map(TrackedMapEntity::toDomain).toList();
    }
}
