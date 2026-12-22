package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.users.application.port.out.AlertMapPort;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@SecondaryAdapter
@Repository
public class AlertMapJPARepository implements AlertMapPort {

    private final SpringDataAlertMapRepository repository;

    @Override
    @Transactional
    public void save(AlertMap map) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    @Transactional
    public void deleteById(UUID mapId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlertMap> findBySource(String provider, String externalId) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
