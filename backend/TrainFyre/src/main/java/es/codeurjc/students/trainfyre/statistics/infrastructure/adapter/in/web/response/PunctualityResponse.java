package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.DayPart;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Punctuality;
import es.codeurjc.students.trainfyre.statistics.domain.PunctualityReport;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * How the trips of a map or a line arrived, as the API shows it. The line id is {@code null} for a whole map, and the period goes
 * from its first to its last day, both included.
 */
public record PunctualityResponse(
        UUID mapId,
        Long lineId,
        Granularity granularity,
        LocalDate periodStart,
        LocalDate periodEnd,
        PunctualityFiguresResponse whole,
        Map<DayPart, PunctualityFiguresResponse> byDayPart
) {

    public static PunctualityResponse from(PunctualityReport report) {
        return switch (report.key().target()) {
            case MapTarget map -> responseOf(report, map.mapId(), null);
            case LineTarget line -> responseOf(report, line.mapId(), line.lineId());
        };
    }

    private static PunctualityResponse responseOf(PunctualityReport report, UUID mapId, Long lineId) {
        StatisticKey key = report.key();
        Map<DayPart, PunctualityFiguresResponse> byDayPart = new EnumMap<>(DayPart.class);
        for (Map.Entry<DayPart, Punctuality> part : report.byDayPart().entrySet()) {
            byDayPart.put(part.getKey(), PunctualityFiguresResponse.from(part.getValue()));
        }

        return new PunctualityResponse(mapId, lineId, key.granularity(), key.periodStart(), key.granularity().periodEnd(key.periodStart()),
                PunctualityFiguresResponse.from(report.whole()), byDayPart);
    }
}
