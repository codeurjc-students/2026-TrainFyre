package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticRangeQuery;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;

import java.util.NoSuchElementException;

/**
 * Finds the first and the last day that a map has statistics of.
 *
 * @throws NoSuchElementException if the map has no statistics yet
 */
public interface GetStatisticRangeUseCase extends UseCase<GetStatisticRangeQuery, StatisticRange> { }
