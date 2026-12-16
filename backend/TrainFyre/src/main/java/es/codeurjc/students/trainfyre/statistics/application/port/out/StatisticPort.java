package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Where statistics are stored. They are only inserted, never updated.
 */
@SecondaryPort
public interface StatisticPort extends EntityPort<Statistic, StatisticKey> {
}
