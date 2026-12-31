package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface SpringDataLineServiceDayRepository extends JpaRepository<LineServiceDayEntity, LineServiceDayEntityId> {

    @Query("""
            SELECT d FROM LineServiceDayEntity d WHERE d.id.provider = :provider AND d.id.mapExternalId = :mapExternalId
            AND d.id.lineExternalId IN :lineExternalIds AND d.id.serviceDate BETWEEN :from AND :to""")
    List<LineServiceDayEntity> findAllBetween(
            String provider, String mapExternalId, Collection<String> lineExternalIds, LocalDate from, LocalDate to);

    @Query("SELECT d.id FROM LineServiceDayEntity d WHERE d.compacted = false")
    List<LineServiceDayEntityId> findAllOpenIds();
}
