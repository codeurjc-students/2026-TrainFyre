package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.users.application.port.out.AlertLogPort;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@SecondaryAdapter
@Repository
public class AlertLogJPARepository implements AlertLogPort {

    private final SpringDataAlertLogRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> alreadyAlerted(UUID incidenceId, long version, Collection<UUID> userIds) {
        if (userIds.isEmpty()) return Set.of();

        return repository.findByIncidenceIdAndVersionAndUserIdIn(incidenceId, version, userIds).stream()
                .map(AlertLogEntity::getUserId)
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional
    public Set<UUID> note(UUID incidenceId, long version, Collection<UUID> userIds) {
        repository.saveAll(userIds.stream().map(userId -> new AlertLogEntity(incidenceId, version, userId)).toList());
        return Set.copyOf(userIds);
    }
}
