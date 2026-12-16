package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.LocalDate;
import java.util.List;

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
     * Finds the statistics of a target and granularity whose period starts between two days, both included.
     *
     * @return the statistics found, in no particular order, or an empty list if there are none
     * @throws NullPointerException if an argument is {@code null}
     */
    List<Statistic> findAllByTargetAndGranularityBetween(StatisticTarget target, Granularity granularity, LocalDate from, LocalDate to);
}
