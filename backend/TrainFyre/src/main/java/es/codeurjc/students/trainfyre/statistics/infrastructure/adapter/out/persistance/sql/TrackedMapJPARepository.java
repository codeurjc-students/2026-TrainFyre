package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@AllArgsConstructor
@SecondaryAdapter
@Repository
public class TrackedMapJPARepository implements TrackedMapPort {

    private final SpringDataTrackedMapRepository repository;

    @Override
    public void save(TrackedMap map) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Optional<TrackedMap> findById(UUID mapId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Optional<TrackedMap> findActiveBySource(String provider, String externalId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public List<TrackedMap> findAllActive() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
