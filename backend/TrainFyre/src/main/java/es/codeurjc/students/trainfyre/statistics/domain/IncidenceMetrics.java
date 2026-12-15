package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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

    public IncidenceMetrics {
        Objects.requireNonNull(countBySeverity, "count by severity should not be null");
        Objects.requireNonNull(countByCause, "count by cause should not be null");
        Objects.requireNonNull(countByStartHour, "count by start hour should not be null");
        Objects.requireNonNull(countByWeekday, "count by weekday should not be null");
        Objects.requireNonNull(totalDuration, "total duration should not be null");
        Objects.requireNonNull(longestIncidence, "longest incidence should not be null");
        Objects.requireNonNull(affectedTime, "affected time should not be null");

        requireNoNulls(countBySeverity.keySet(), "count by severity keys should not be null");
        requireNoNulls(countBySeverity.values(), "count by severity values should not be null");
        requireNoNulls(countByCause.keySet(), "count by cause keys should not be null");
        requireNoNulls(countByCause.values(), "count by cause values should not be null");
        requireNoNulls(countByStartHour, "count by start hour values should not be null");
        requireNoNulls(countByWeekday, "count by weekday values should not be null");

        if(incidenceCount < 0) throw new IllegalArgumentException("incidence count should not be negative");
        if(lastingCount < 0) throw new IllegalArgumentException("lasting count should not be negative");

        if(
                incidenceCount < countBySeverity.values().stream().mapToInt(Integer::intValue).sum()
                || incidenceCount < countByCause.values().stream().mapToInt(Integer::intValue).sum()
        ) throw new IllegalArgumentException("incidence count cannot be lower than mapped counts");

        if(!countBySeverity.keySet().equals(Set.of(Severity.values()))) throw new IllegalArgumentException("countBySeverity map should contain all cause keys");
        if(!countByCause.keySet().equals(Set.of(Cause.values()))) throw new IllegalArgumentException("countByCause map should contain all cause keys");

        if(countByStartHour.size() != 24) throw new IllegalArgumentException("count by start hour size should be 24");
        if(countByWeekday.size() != 7) throw new IllegalArgumentException("count by weekday size should be 7");

        if(
                hasNegative(countBySeverity.values())
                || hasNegative(countByCause.values())
                || hasNegative(countByStartHour)
                || hasNegative(countByWeekday)
        ) throw new IllegalArgumentException("counts should not be negative");

        if(lastingCount > incidenceCount) throw new IllegalArgumentException("lasting count cannot be higher than incidence count");

        if(
                sum(countBySeverity.values()) != incidenceCount
                || sum(countByCause.values()) != incidenceCount
        ) throw new IllegalArgumentException("incidence count should be equal to mapped counts");

        if(totalDuration.isNegative()) throw new IllegalArgumentException("total duration should not be negative");
        if(affectedTime.isNegative()) throw new IllegalArgumentException("affected time should not be negative");
        if(longestIncidence.isNegative()) throw new IllegalArgumentException("longest incidence should not be negative");

        if(longestIncidence.compareTo(affectedTime) > 0) throw new IllegalArgumentException("longest incidence cannot be longer than affected time");
        if(affectedTime.compareTo(totalDuration) > 0) throw new IllegalArgumentException("affected time cannot be longer than total duration");

        countBySeverity = Map.copyOf(countBySeverity);
        countByCause = Map.copyOf(countByCause);
        countByStartHour = List.copyOf(countByStartHour);
        countByWeekday = List.copyOf(countByWeekday);
    }

    private static void requireNoNulls(Collection<?> values, String message) {
        values.forEach(value -> Objects.requireNonNull(value, message));
    }

    private static boolean hasNegative(Collection<Integer> counts) {
        return counts.stream().anyMatch(count -> count < 0);
    }

    private static int sum(Collection<Integer> counts) {
        return counts.stream().mapToInt(Integer::intValue).sum();
    }


}