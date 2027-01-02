package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.util.Objects;

/**
 * Asks for the statistic of each day of a period.
 *
 * @param period what the statistics are about and the period that has the days
 * @throws NullPointerException if the period is {@code null}
 */
@QueryModel
public record GetDailyStatisticsQuery(StatisticKey period) {

    public GetDailyStatisticsQuery {
        Objects.requireNonNull(period, "period should not be null");
    }
}
