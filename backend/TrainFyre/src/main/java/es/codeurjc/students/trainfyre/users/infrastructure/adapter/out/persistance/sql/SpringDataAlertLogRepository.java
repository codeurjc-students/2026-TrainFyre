package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface SpringDataAlertLogRepository extends JpaRepository<AlertLogEntity, AlertLogEntity.Key> {

    /**
     * Inserts the rows that are missing and answers their users. The database decides which ones, so of two changes
     * handled at the same time only one gets each user. The fixed order keeps them from blocking each other.
     */
    @Query(nativeQuery = true, value = """
            insert into user_incidence_alerts (incidence_id, incidence_version, user_id)
            select :incidenceId, :version, id from users where id in (:userIds) order by id
            on conflict do nothing
            returning user_id""")
    Set<UUID> insertMissing(UUID incidenceId, long version, Collection<UUID> userIds);
}
