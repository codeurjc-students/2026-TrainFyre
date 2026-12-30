package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.network.application.port.out.StopPort;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/** SQL adapter of {@link StopPort}. */
@RequiredArgsConstructor
@SecondaryAdapter
@Repository
public class StopJPARepository implements StopPort {

    private final StopRepository repository;
    private final EntityManager entityManager;

    @Override
    public List<Stop> findAllOf(MapId mapId) {
        Objects.requireNonNull(mapId, "map id should not be null");

        return repository.findAllOf(mapId.value()).stream().map(StopEntity::toDomain).toList();
    }

    /**
     * Deletes the stored stops and inserts the given ones. The stops of a map almost never change, so finding out which ones did
     * is not worth it. They are persisted without {@code save}, which would first look for each of them.
     */
    @Override
    @Transactional
    public void replaceAllOf(MapId mapId, Collection<Stop> stops) {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(stops, "stops should not be null");

        repository.deleteAllOf(mapId.value());
        TransportMapEntity map = entityManager.getReference(TransportMapEntity.class, mapId.value());
        stops.forEach(stop -> entityManager.persist(new StopEntity(stop, map)));
    }
}
