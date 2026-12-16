package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;

import java.time.LocalDate;
import java.util.UUID;

public record StatisticResponse(
        UUID mapId,
        Long lineId,
        Granularity granularity,
        LocalDate periodStart,
        LocalDate periodEnd,
        IncidenceMetricsResponse metrics
) {

    public static StatisticResponse from(Statistic statistic) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
