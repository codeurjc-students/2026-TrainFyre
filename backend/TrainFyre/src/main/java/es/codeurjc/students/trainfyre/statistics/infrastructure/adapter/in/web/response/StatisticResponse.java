package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;

import java.time.LocalDate;
import java.util.UUID;

/**
 * A statistic as the API shows it. The line id is {@code null} for a whole map, and the period goes from its first
 * to its last day, both included.
 */
public record StatisticResponse(
        UUID mapId,
        Long lineId,
        Granularity granularity,
        LocalDate periodStart,
        LocalDate periodEnd,
        IncidenceMetricsResponse metrics
) {

    public static StatisticResponse from(Statistic statistic) {
        StatisticKey key = statistic.key();

        return switch (key.target()) {
            case MapTarget map -> responseOf(key, map.mapId(), null, statistic);
            case LineTarget line -> responseOf(key, line.mapId(), line.lineId(), statistic);
        };
    }

    private static StatisticResponse responseOf(StatisticKey key, UUID mapId, Long lineId, Statistic statistic) {
        return new StatisticResponse(
                mapId,
                lineId,
                key.granularity(),
                key.periodStart(),
                key.granularity().periodEnd(key.periodStart()),
                IncidenceMetricsResponse.from(statistic.metrics()));
    }
}
