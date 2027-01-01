package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Stores statistics in the relational database. Every statistic is a row whose primary key is its target, granularity
 * and period start, so a key can be stored only once.
 */
@AllArgsConstructor
@SecondaryAdapter
@Repository
public class StatisticJPARepository implements StatisticPort {

    private static final String MAP_ID_REQUIRED = "map id should not be null";
    private static final String GRANULARITY_REQUIRED = "granularity should not be null";

    private final SpringDataStatisticRepository repository;

    /**
     * Only inserts, and flushes so a stored key surfaces here, not at commit.
     *
     * @throws StatisticAlreadyExistsException if a statistic with the same key is already stored
     */
    @Override
    public void save(Statistic statistic) {
        Objects.requireNonNull(statistic, "statistic should not be null");
        try {
            repository.saveAndFlush(new StatisticEntity(statistic));
        } catch (DataIntegrityViolationException e) {
            throw new StatisticAlreadyExistsException("a statistic already exists with key " + statistic.key());
        }
    }

    /**
     * @throws NoSuchElementException if no statistic has the key
     */
    @Override
    public Statistic findById(StatisticKey key, Class<Statistic> statisticClass) {
        Objects.requireNonNull(key, "key should not be null");

        return repository.findById(StatisticEntityId.of(key))
                .map(StatisticEntity::toDomain)
                .orElseThrow(() -> new NoSuchElementException("Statistic not found: " + key));
    }

    @Override
    public List<Statistic> findAllLinesOfMap(UUID mapId, Granularity granularity, LocalDate day) {
        Objects.requireNonNull(mapId, MAP_ID_REQUIRED);
        Objects.requireNonNull(granularity, GRANULARITY_REQUIRED);
        Objects.requireNonNull(day, "day should not be null");

        return repository.findAllByIdTargetTypeAndIdMapIdAndIdGranularityAndIdPeriodStart(
                        StatisticTargetType.LINE, mapId, granularity, granularity.periodStart(day))
                .stream()
                .map(StatisticEntity::toDomain)
                .toList();
    }

    @Override
    public boolean existsByKey(StatisticKey key) {
        Objects.requireNonNull(key, "key should not be null");

        return repository.existsById(StatisticEntityId.of(key));
    }

    @Override
    public Set<StatisticTarget> findTargetsBetween(UUID mapId, Granularity granularity, LocalDate from, LocalDate to) {
        Objects.requireNonNull(mapId, MAP_ID_REQUIRED);
        Objects.requireNonNull(granularity, GRANULARITY_REQUIRED);
        Objects.requireNonNull(from, "from should not be null");
        Objects.requireNonNull(to, "to should not be null");

        return repository.findIdsOfMapBetween(mapId, granularity, from, to).stream()
                .map(StatisticEntityId::target)
                .collect(Collectors.toSet());
    }

    /**
     * @throws NullPointerException if an argument is {@code null}
     */
    @Override
    public List<Statistic> findAllByTargetAndGranularityBetween(StatisticTarget target, Granularity granularity, LocalDate from, LocalDate to) {
        Objects.requireNonNull(target, "target should not be null");
        Objects.requireNonNull(granularity, GRANULARITY_REQUIRED);
        Objects.requireNonNull(from, "from should not be null");
        Objects.requireNonNull(to, "to should not be null");

        StatisticEntityId id = StatisticEntityId.of(new StatisticKey(target, granularity, from));

        return repository.findAllByTargetAndGranularityBetween(
                        id.getTargetType(), id.getMapId(), id.getLineId(), granularity, from, to)
                .stream()
                .map(StatisticEntity::toDomain)
                .toList();
    }

    @Override
    public Optional<StatisticRange> findDaysOfMap(UUID mapId) {
        Objects.requireNonNull(mapId, MAP_ID_REQUIRED);

        return repository.findDays(StatisticTargetType.MAP, mapId, Granularity.DAY);
    }
}
