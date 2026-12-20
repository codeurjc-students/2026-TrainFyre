package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * What happened in a period as the API shows it. The durations are ISO-8601 and the lists start at hour 0 and on
 * Monday.
 */
public record IncidenceMetricsResponse(
        int incidenceCount,
        Map<Severity, Integer> countBySeverity,
        Map<Cause, Integer> countByCause,
        List<Integer> countByStartHour,
        List<Integer> countByWeekday,
        int lastingIncidenceCount,
        Duration totalDuration,
        Duration longestIncidence,
        Duration affectedTime
) {

    public static IncidenceMetricsResponse from(IncidenceMetrics metrics) {
        return new IncidenceMetricsResponse(
                metrics.incidenceCount(),
                metrics.countBySeverity(),
                metrics.countByCause(),
                metrics.countByStartHour(),
                metrics.countByWeekday(),
                metrics.lastingIncidenceCount(),
                metrics.totalDuration(),
                metrics.longestIncidence(),
                metrics.affectedTime());
    }
}
