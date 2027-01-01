package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Where statistics are stored. They are only inserted, never updated.
 */
@SecondaryPort
public interface StatisticPort extends EntityPort<Statistic, StatisticKey> {

    /**
     * @return whether a statistic with the key is stored
     * @throws NullPointerException if {@code key} is {@code null}
     */
    boolean existsByKey(StatisticKey key);

    /**
     * Finds the statistics of every line of a map for the period of the granularity that contains the day. The
     * statistic of the whole map is not included.
     *
     * @return the statistics found, in no particular order, or an empty list if there are none
     * @throws NullPointerException if an argument is {@code null}
     */
    List<Statistic> findAllLinesOfMap(UUID mapId, Granularity granularity, LocalDate day);

    /**
     * Finds what of a map has any statistic of the granularity whose period starts between two days, both included: the
     * whole map, some of its lines or both.
     *
     * @return the targets found, or an empty set if there are none
     * @throws NullPointerException if an argument is {@code null}
     */
    Set<StatisticTarget> findTargetsBetween(UUID mapId, Granularity granularity, LocalDate from, LocalDate to);

    /**
     * Finds the statistics of a target and granularity whose period starts between two days, both included.
     *
     * @return the statistics found, in no particular order, or an empty list if there are none
     * @throws NullPointerException if an argument is {@code null}
     */
    List<Statistic> findAllByTargetAndGranularityBetween(StatisticTarget target, Granularity granularity, LocalDate from, LocalDate to);

    /**
     * Finds the first and the last day that a map has a statistic of. The days of its lines are not looked at.
     *
     * @return the days, or nothing if the map has no statistic of any day
     * @throws NullPointerException if {@code mapId} is {@code null}
     */
    Optional<StatisticRange> findDaysOfMap(UUID mapId);
}
