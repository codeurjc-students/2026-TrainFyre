package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataIncidenceRepository extends JpaRepository<IncidenceEntity, UUID>, JpaSpecificationExecutor<IncidenceEntity> {

    @Query("""
        SELECT i
        FROM IncidenceEntity i
        WHERE i.dismissed = false
        ORDER BY i.id ASC
    """)
    Slice<IncidenceEntity> findAllSlice(Pageable pageable);

    @Modifying
    @Query("""
        UPDATE IncidenceEntity i
        SET i.lastReportedAt = :now
        WHERE i.id = :id AND (i.lastReportedAt IS NULL OR i.lastReportedAt < :lastNote)
    """)
    void noteReported(@Param("id") UUID id, @Param("now") Instant now, @Param("lastNote") Instant lastNote);

    @Modifying
    @Query("UPDATE IncidenceEntity i SET i.lastSeenAt = :now WHERE i.id = :id AND i.openEnded = true")
    void noteSeen(@Param("id") UUID id, @Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM IncidenceEntity i WHERE i.dismissed = false AND i.endsAt < :end AND i.lastReportedAt < :reported")
    int deleteEndedAndNotReportedSince(@Param("end") ZonedDateTime end, @Param("reported") Instant reported);

    @Modifying
    @Query("DELETE FROM IncidenceEntity i WHERE i.dismissed = true AND i.lastReportedAt < :reported")
    int deleteDismissedAndNotReportedSince(@Param("reported") Instant reported);

    Optional<IncidenceEntity> findByIdAndDismissedFalse(UUID id);

    long countByDismissedFalse();

    Optional<IncidenceEntity> findByMapProviderAndExternalId(String mapProvider, String externalId);

    List<IncidenceEntity> findAllByMapProviderAndMapExternalIdAndTimestampBeforeAndDismissedFalse(String mapProvider, String mapExternalId, ZonedDateTime before);
}