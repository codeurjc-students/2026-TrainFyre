package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.scylla;

import com.datastax.oss.driver.api.core.CqlSession;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;

import java.time.Clock;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores the incidences in ScyllaDB.
 */
@SecondaryAdapter
public class ScyllaIncidenceAdapter implements IncidencePort {

    public ScyllaIncidenceAdapter(CqlSession session, Clock clock) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void save(Incidence incidence) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Incidence findById(UUID id, Class<Incidence> incidenceClass) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Optional<Incidence> findByExternalId(String provider, String externalId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<Incidence> findAllByMapStartingBefore(String provider, String mapExternalId, ZonedDateTime before) {
        throw new UnsupportedOperationException();
    }

    @Override
    public PagedResponse<Incidence> findAll(Pageable pageable) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Void delete(UUID id) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void noteReported(UUID id, Instant now) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int deleteEndedAndNotReportedSince(Instant end, Instant reported) {
        throw new UnsupportedOperationException();
    }
}
