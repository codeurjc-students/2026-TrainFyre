package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SpringDataAlertLogRepository extends JpaRepository<AlertLogEntity, AlertLogEntity.Key> {

    List<AlertLogEntity> findByIncidenceIdAndVersionAndUserIdIn(UUID incidenceId, long version, Collection<UUID> userIds);
}
