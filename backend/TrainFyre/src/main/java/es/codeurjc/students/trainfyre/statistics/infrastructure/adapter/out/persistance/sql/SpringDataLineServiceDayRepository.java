package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import jakarta.persistence.QueryHint;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface SpringDataLineServiceDayRepository extends JpaRepository<LineServiceDayEntity, LineServiceDayEntityId> {

    /** They are only read, so Hibernate does not have to keep a copy of each one. */
    @QueryHints(@QueryHint(name = HibernateHints.HINT_READ_ONLY, value = "true"))
    @Query("""
            SELECT d FROM LineServiceDayEntity d WHERE d.id.provider = :provider AND d.id.mapExternalId = :mapExternalId
            AND d.id.lineExternalId IN :lineExternalIds AND d.id.serviceDate BETWEEN :from AND :to
            AND EXISTS (SELECT 1 FROM LineServiceDayEntity k WHERE k.id.provider = :provider AND k.id.mapExternalId = :mapExternalId
                AND k.id.lineExternalId IN :lineExternalIds AND k.id.serviceDate BETWEEN :from AND :to AND k.knownTrips = true)""")
    List<LineServiceDayEntity> findAllBetween(
            String provider, String mapExternalId, Collection<String> lineExternalIds, LocalDate from, LocalDate to);

    @Query("SELECT d.id FROM LineServiceDayEntity d WHERE d.compacted = false")
    List<LineServiceDayEntityId> findAllOpenIds();
}
