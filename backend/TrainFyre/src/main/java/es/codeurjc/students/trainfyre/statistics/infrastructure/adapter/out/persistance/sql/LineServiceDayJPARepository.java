package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@SecondaryAdapter
@AllArgsConstructor
public class LineServiceDayJPARepository implements LineServiceDayPort {

    private final SpringDataLineServiceDayRepository repository;

    @Override
    public Optional<LineServiceDay> findById(LineServiceDayId id) {
        Objects.requireNonNull(id, "id should not be null");

        return repository.findById(LineServiceDayEntityId.of(id)).map(LineServiceDayEntity::toDomain);
    }

    @Override
    public List<LineServiceDay> findAllBetween(
            DataSource map, Collection<String> lineExternalIds, LocalDate from, LocalDate to) {
        return repository.findAllBetween(map.provider(), map.externalId(), lineExternalIds, from, to).stream()
                .map(LineServiceDayEntity::toDomain).toList();
    }

    @Override
    public List<LineServiceDayId> findAllOpenIds() {
        return repository.findAllOpenIds().stream().map(LineServiceDayEntityId::toDomain).toList();
    }

    @Override
    public void save(LineServiceDay day) {
        Objects.requireNonNull(day, "day should not be null");
        try {
            repository.saveAndFlush(new LineServiceDayEntity(day));
        } catch (OptimisticLockingFailureException e) {
            throw new ConcurrentLineServiceDayUpdateException("the service day " + day.getId() + " was changed by another transaction");
        }
    }
}
