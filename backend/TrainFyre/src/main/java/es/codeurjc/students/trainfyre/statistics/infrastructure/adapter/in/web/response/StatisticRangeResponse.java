package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;

import java.time.LocalDate;

/**
 * The days that a map has statistics of, as the API shows them; both are included.
 */
public record StatisticRangeResponse(LocalDate firstDay, LocalDate lastDay) {

    public static StatisticRangeResponse from(StatisticRange range) {
        return new StatisticRangeResponse(range.firstDay(), range.lastDay());
    }
}
