package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * SQL adapter of {@link TransportMapPort}. The maps are rebuilt with all their lines, so the operations that
 * read them run in a read-only transaction, and the maps it returns are detached from the persistence.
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

    /**
     * Deletes the map with that id together with its lines, whatever its version, even if another
     * transaction modified or deleted it in the meantime. It does nothing if no map has that id, so it is
     * idempotent.
     *
     * @throws NullPointerException if {@code id} is {@code null}
     */
    @Override
    @Transactional
    public Void delete(UUID id) {
        Objects.requireNonNull(id, "id should not be null");

        mapRepository.deleteMapById(id);
        return null;
    }

    /**
     * Inserts a map without version and updates one that has it, inserting, updating and deleting its lines
     * to match. It flushes so a violation of the unique source and a stale version surface here, not at
     * commit, and it forces the version of an existing map to increase even when only its lines changed. The
     * lines that are inserted get their ids in the database, but the given map is not updated with them: load
     * it again to read them.
     *
     * @throws NullPointerException if {@code map} is {@code null}
     * @throws MapAlreadyExistsException if another map has the same source
     * @throws ConcurrentMapUpdateException if the map was saved by another transaction since it was loaded
     */
    @Override
    @Transactional
    public void save(TransportMap map) {
        Objects.requireNonNull(map, "map should not be null");

        boolean existing = map.getVersion() != null;
        try {
            TransportMapEntity managed = mapRepository.saveAndFlush(new TransportMapEntity(map));
            if (existing) {
                entityManager.lock(managed, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
                entityManager.flush();
            }
        } catch (OptimisticLockingFailureException e) {
            throw new ConcurrentMapUpdateException("the map " + map.getId().value() + " was changed by another transaction");
        } catch (DataIntegrityViolationException e) {
            if (!violatesSourceConstraint(e)) {
                throw e;
            }
            throw new MapAlreadyExistsException(
                    "a map with source " + map.getMapMetadata().source() + " already exists");
        }
    }

    private static boolean violatesSourceConstraint(DataIntegrityViolationException exception) {
        String cause = exception.getMostSpecificCause().getMessage();
        return cause != null && cause.contains(TransportMapEntity.SOURCE_CONSTRAINT);
    }

    /**
     * Runs in a read-only transaction because rebuilding the map reads its lines, which are lazy. The
     * returned map is a plain domain object, detached from the persistence: changing it saves nothing until
     * it is passed to {@link #save(TransportMap)}. The class argument is not used.
     *
     * @throws NullPointerException if {@code id} is {@code null}
     * @throws MapNotFoundException if no map has that id
     */
    @Override
    @Transactional(readOnly = true)
    public TransportMap findById(UUID id, Class<TransportMap> transportMapClass) {
        Objects.requireNonNull(id, "id should not be null");

        return mapRepository.findById(id)
                .map(TransportMapEntity::toDomain)
                .orElseThrow(() -> new MapNotFoundException("no map with id " + id + " exists"));
    }

    /**
     * Finds the slice at the page and size of the given {@link Pageable}. The first page is 0.
     * The maps are ordered by name ignoring case and then by id, so the pages neither repeat nor skip maps.
     * The result says whether another slice follows, but not how many maps exist in total. It runs in a
     * read-only transaction because rebuilding each map reads its lines, which are lazy.
     *
     * @throws NullPointerException if {@code pageable} is {@code null}
     */
    @Override
    @Transactional(readOnly = true)
    public SliceResponse<TransportMap> findSlice(Pageable pageable) {
        Objects.requireNonNull(pageable, "pageable should not be null");

        return toDomain(mapRepository.findAllSlice(PageRequest.of(pageable.page(), pageable.size())));
    }

    /**
     * The same order and the same read-only transaction as {@link #findSlice(Pageable)}.
     *
     * @throws NullPointerException if any argument is {@code null}
     */
    @Override
    @Transactional(readOnly = true)
    public SliceResponse<TransportMap> findSliceWithAnyOf(Set<LineId> lines, Pageable pageable) {
        Objects.requireNonNull(lines, "lines should not be null");
        Objects.requireNonNull(pageable, "pageable should not be null");

        return toDomain(mapRepository.findSliceWithAnyOf(
                lines.stream().map(LineId::value).toList(), PageRequest.of(pageable.page(), pageable.size())));
    }

    private static SliceResponse<TransportMap> toDomain(Slice<TransportMapEntity> slice) {
        return new SliceResponse<>(
                slice.map(TransportMapEntity::toDomain).getContent(),
                slice.getNumber(),
                slice.hasNext());
    }
}
