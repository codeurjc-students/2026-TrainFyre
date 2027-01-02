package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetDailyStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;

import java.util.List;

/**
 * Finds the statistic of each day of a period, from the first day to the last. The days without a statistic are left
 * out, which is not the same as a day with no incidences.
 */
public interface GetDailyStatisticsUseCase extends UseCase<GetDailyStatisticsQuery, List<Statistic>> { }
