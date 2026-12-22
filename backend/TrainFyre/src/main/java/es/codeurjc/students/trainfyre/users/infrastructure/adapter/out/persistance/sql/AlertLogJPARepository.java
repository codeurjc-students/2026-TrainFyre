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
    @Transactional(readOnly = true)
    public Set<UUID> alreadyAlerted(UUID incidenceId, long version, Collection<UUID> userIds) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    @Transactional
    public void record(UUID incidenceId, long version, Collection<UUID> userIds) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
