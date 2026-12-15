package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@ValueObject
public record IncidenceMetrics(
        int incidenceCount,
        Map<Severity, Integer> countBySeverity,
        Map<Cause, Integer> countByCause,
        List<Integer> countByStartHour,
        List<Integer> countByWeekday,
        int lastingCount,
        Duration totalDuration,
        Duration longestIncidence,
        Duration affectedTime
)
{

}