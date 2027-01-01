package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMapPort;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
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
        Objects.requireNonNull(map, "map should not be null");
        repository.save(new AlertMapEntity(map));
    }

    @Override
    @Transactional
    public void deleteById(UUID mapId) {
        Objects.requireNonNull(mapId, "map id should not be null");
        repository.deleteById(mapId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlertMap> findBySource(DataSource source) {
        return repository.findByProviderAndExternalId(source.provider(), source.externalId()).map(AlertMapEntity::toDomain);
    }
}
