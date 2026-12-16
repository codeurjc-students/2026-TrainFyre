package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;

/**
 * @throws java.util.NoSuchElementException if no statistic has the key
 */
public interface GetStatisticUseCase extends UseCase<GetStatisticQuery, Statistic> { }
