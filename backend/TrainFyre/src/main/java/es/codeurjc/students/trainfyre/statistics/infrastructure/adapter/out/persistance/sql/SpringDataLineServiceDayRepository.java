package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SpringDataLineServiceDayRepository extends JpaRepository<LineServiceDayEntity, LineServiceDayEntityId> {

    @Query("SELECT d.id FROM LineServiceDayEntity d WHERE d.compacted = false")
    List<LineServiceDayEntityId> findAllOpenIds();
}
