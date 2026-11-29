package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * SQL adapter of {@link TransportMapPort}. Only {@code findBySource} is implemented so far: the other
 * operations fail loudly with {@link UnsupportedOperationException} until their persistence exists.
 */
@RequiredArgsConstructor
@SecondaryAdapter
@Repository
public class TransportMapJPARepository implements TransportMapPort {

    private final TransportMapRepository mapRepository;
    private final EntityManager entityManager;

    /**
     * Runs in a read-only transaction because rebuilding the map reads its lines, which are lazy.
     *
     * @throws NullPointerException if {@code source} is {@code null}
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<TransportMap> findBySource(DataSource source) {
        Objects.requireNonNull(source, "source should not be null");

        return mapRepository.findByProviderAndExternalId(source.provider(), source.externalId())
                .map(TransportMapEntity::toDomain);
    }

    @Override
    public Void delete(UUID id) {
        throw new UnsupportedOperationException();
    }

    @Override
    @Transactional
    public void save(TransportMap map) {
        Objects.requireNonNull(map, "map should not be null");

        boolean existing = map.getVersion() != null;
        try {
            TransportMapEntity managed = mapRepository.saveAndFlush(new TransportMapEntity(map));
            if (existing) {
                entityManager.lock(managed, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
            }
        } catch (DataIntegrityViolationException e) {
            throw new MapAlreadyExistsException(
                    "a map with source " + map.getMapMetadata().source() + " already exists");
        }
    }

    @Override
    public TransportMap findById(UUID id, Class<TransportMap> transportMapClass) {
        throw new UnsupportedOperationException();
    }

    /**
     * Finds the slice at the page and size of the given {@link Pageable}. The first page is 0.
     * The result says whether another slice follows, but not how many elements exist in total.
     */
    @Override
    public SliceResponse<TransportMap> findSlice(Pageable pageable) {
        throw new UnsupportedOperationException();
    }
}
