package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface TransportMapRepository extends JpaRepository<TransportMapEntity, UUID> {

    Optional<TransportMapEntity> findByProviderAndExternalId(String provider, String externalId);

    /**
     * Deletes the map with that id in a single statement, without loading it, so its version is not checked.
     * The database deletes its lines. It flushes first and clears the persistence context afterwards, so no
     * stale copy of the map or its lines stays managed.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from TransportMapEntity m where m.id = :id")
    void deleteMapById(@Param("id") UUID id);

    /**
     * Finds the slice of maps at the given page, ordered by name ignoring case and then by id, so the order
     * is the same on every page. It does not count the total. The lines are not fetched here: they are loaded
     * lazily, so call it inside a transaction.
     */
    @Query("select m from TransportMapEntity m order by lower(m.name) asc, m.id asc")
    Slice<TransportMapEntity> findAllSlice(Pageable pageable);

    /** Like {@link #findAllSlice(Pageable)}, only with the maps that have any of those lines. */
    @Query("""
            select m from TransportMapEntity m
            where exists (select 1 from LineEntity l where l.map = m and l.id in :lineIds)
            order by lower(m.name) asc, m.id asc
            """)
    Slice<TransportMapEntity> findSliceWithAnyOf(@Param("lineIds") Collection<Long> lineIds, Pageable pageable);
}
