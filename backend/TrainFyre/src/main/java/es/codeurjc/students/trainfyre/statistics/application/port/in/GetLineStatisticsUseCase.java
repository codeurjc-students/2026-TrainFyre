package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLineStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;

import java.util.List;

/**
 * Finds the statistics of every line of a map for a period. A period without statistics gives an empty list, not an
 * error.
 */
public interface GetLineStatisticsUseCase extends UseCase<GetLineStatisticsQuery, List<Statistic>> { }
