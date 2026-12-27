package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.users.application.port.out.AlertLogPort;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

@RequiredArgsConstructor
@SecondaryAdapter
@Repository
public class AlertLogJPARepository implements AlertLogPort {

    private final SpringDataAlertLogRepository repository;

    @Override
    @Transactional
    public Set<UUID> note(UUID incidenceId, long version, Collection<UUID> userIds) {
        return userIds.isEmpty() ? Set.of() : repository.insertMissing(incidenceId, version, userIds);
    }
}
