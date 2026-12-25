package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * What happened in a period, kept instead of the incidences once they expire. Every value is a count, a sum or a
 * maximum, so the metrics of several periods can be merged into those of a longer one.
 * <p>
 * Collections are copied on creation and cannot be modified afterwards.
 *
 * @param incidenceCount         how many incidences there were on each day of the period, added up: one that lasts ten
 *                               days counts ten times, because there was an incidence on each of them
 * @param countBySeverity        incidences of each severity, with every severity present; they add up to
 *                               {@code incidenceCount}
 * @param countByCause           incidences of each cause, with every cause present; they add up to
 *                               {@code incidenceCount}
 * @param countByStartHour       incidences by the hour they started, from 0 to 23. They may add up to less than
 *                               {@code incidenceCount}, because only the incidences that affect the service are counted, and
 *                               only on the day they start
 * @param countByWeekday         incidences by the day of the week they started, from 0 (Monday) to 6 (Sunday). They
 *                               may add up to less than {@code incidenceCount} for the same reason
 * @param lastingIncidenceCount  how many of the incidences affected the service for a while: they have a duration and are
 *                               not informational; never more than {@code incidenceCount}
 * @param totalDuration          the sum of the durations of those incidences
 * @param longestIncidence       the duration of the longest incidence; never longer than {@code affectedTime}
 * @param affectedTime           how long there was at least one incidence, with overlaps counted once; never longer
 *                               than {@code totalDuration}
 * @throws NullPointerException     if a collection, a duration, or a key, value or element of a collection is
 *                                  {@code null}
 * @throws IllegalArgumentException if a map misses a severity or a cause, a list does not have 24 hours or 7 days,
 *                                  a count or a duration is negative, or the values contradict each other
 */
@ValueObject
public record IncidenceMetrics(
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

    public static final int HOURS_PER_DAY = 24;
    public static final int DAYS_PER_WEEK = 7;

    private static final String COUNT_BY_SEVERITY = "count by severity";
    private static final String COUNT_BY_CAUSE = "count by cause";
    private static final String COUNT_BY_START_HOUR = "count by start hour";
    private static final String COUNT_BY_WEEKDAY = "count by weekday";

    public IncidenceMetrics {
        Objects.requireNonNull(countBySeverity, "count by severity should not be null");
        Objects.requireNonNull(countByCause, "count by cause should not be null");
        Objects.requireNonNull(countByStartHour, "count by start hour should not be null");
        Objects.requireNonNull(countByWeekday, "count by weekday should not be null");
        Objects.requireNonNull(totalDuration, "total duration should not be null");
        Objects.requireNonNull(longestIncidence, "longest incidence should not be null");
        Objects.requireNonNull(affectedTime, "affected time should not be null");

        requireNoNulls(countBySeverity.keySet(), "count by severity keys");
        requireNoNulls(countBySeverity.values(), "count by severity values");
        requireNoNulls(countByCause.keySet(), "count by cause keys");
        requireNoNulls(countByCause.values(), "count by cause values");
        requireNoNulls(countByStartHour, "count by start hour values");
        requireNoNulls(countByWeekday, "count by weekday values");

        requireEveryConstant(countBySeverity, Severity.class, COUNT_BY_SEVERITY);
        requireEveryConstant(countByCause, Cause.class, COUNT_BY_CAUSE);
        requireSize(countByStartHour, HOURS_PER_DAY, COUNT_BY_START_HOUR);
        requireSize(countByWeekday, DAYS_PER_WEEK, COUNT_BY_WEEKDAY);

        requireNotNegative(incidenceCount, "incidence count");
        requireNotNegative(lastingIncidenceCount, "lasting incidence count");
        requireNotNegative(countBySeverity.values(), COUNT_BY_SEVERITY);
        requireNotNegative(countByCause.values(), COUNT_BY_CAUSE);
        requireNotNegative(countByStartHour, COUNT_BY_START_HOUR);
        requireNotNegative(countByWeekday, COUNT_BY_WEEKDAY);
        requireNotNegative(totalDuration, "total duration");
        requireNotNegative(longestIncidence, "longest incidence");
        requireNotNegative(affectedTime, "affected time");

        requireSum(countBySeverity.values(), incidenceCount, COUNT_BY_SEVERITY);
        requireSum(countByCause.values(), incidenceCount, COUNT_BY_CAUSE);
        if (lastingIncidenceCount > incidenceCount) {
            throw new IllegalArgumentException("lasting incidence count cannot be higher than incidence count");
        }
        if (longestIncidence.compareTo(affectedTime) > 0) {
            throw new IllegalArgumentException("longest incidence cannot be longer than affected time");
        }
        if (affectedTime.compareTo(totalDuration) > 0) {
            throw new IllegalArgumentException("affected time cannot be longer than total duration");
        }

        countBySeverity = Map.copyOf(countBySeverity);
        countByCause = Map.copyOf(countByCause);
        countByStartHour = List.copyOf(countByStartHour);
        countByWeekday = List.copyOf(countByWeekday);
    }

    /** The metrics of a period with no incidences. */
    public static IncidenceMetrics empty() {
        return new IncidenceMetrics(
                0,
                zeroCounts(Severity.class),
                zeroCounts(Cause.class),
                Collections.nCopies(HOURS_PER_DAY, 0),
                Collections.nCopies(DAYS_PER_WEEK, 0),
                0,
                Duration.ZERO,
                Duration.ZERO,
                Duration.ZERO);
    }

    /**
     * The metrics of two periods together, such as two days that make a month. Counts and durations are added and
     * the longest incidence is the longer of the two. The affected time is added too, so it is exact only when the
     * periods do not overlap.
     *
     * @throws NullPointerException if the other metrics are {@code null}
     */
    public IncidenceMetrics merge(IncidenceMetrics other) {
        Objects.requireNonNull(other, "other metrics should not be null");

        return new IncidenceMetrics(
                incidenceCount + other.incidenceCount,
                sumByKey(countBySeverity, other.countBySeverity),
                sumByKey(countByCause, other.countByCause),
                sumByIndex(countByStartHour, other.countByStartHour),
                sumByIndex(countByWeekday, other.countByWeekday),
                lastingIncidenceCount + other.lastingIncidenceCount,
                totalDuration.plus(other.totalDuration),
                longestIncidence.compareTo(other.longestIncidence) >= 0 ? longestIncidence : other.longestIncidence,
                affectedTime.plus(other.affectedTime));
    }

    private static <K> Map<K, Integer> sumByKey(Map<K, Integer> first, Map<K, Integer> second) {
        Map<K, Integer> sums = new HashMap<>(first);
        second.forEach((key, count) -> sums.merge(key, count, Integer::sum));
        return sums;
    }

    private static List<Integer> sumByIndex(List<Integer> first, List<Integer> second) {
        return IntStream.range(0, first.size()).mapToObj(index -> first.get(index) + second.get(index)).toList();
    }

    private static <E extends Enum<E>> Map<E, Integer> zeroCounts(Class<E> type) {
        Map<E, Integer> counts = new EnumMap<>(type);
        for (E constant : type.getEnumConstants()) {
            counts.put(constant, 0);
        }
        return counts;
    }

    private static void requireNoNulls(Collection<?> values, String name) {
        values.forEach(value -> Objects.requireNonNull(value, name + " should not be null"));
    }

    private static <E extends Enum<E>> void requireEveryConstant(Map<E, Integer> counts, Class<E> type, String name) {
        if (!counts.keySet().equals(EnumSet.allOf(type))) {
            throw new IllegalArgumentException(name + " should have a count for every " + type.getSimpleName());
        }
    }

    private static void requireSize(List<Integer> counts, int size, String name) {
        if (counts.size() != size) {
            throw new IllegalArgumentException(name + " should have " + size + " values");
        }
    }

    private static void requireNotNegative(int count, String name) {
        if (count < 0) {
            throw new IllegalArgumentException(name + " should not be negative");
        }
    }

    private static void requireNotNegative(Collection<Integer> counts, String name) {
        counts.forEach(count -> requireNotNegative(count, name));
    }

    private static void requireNotNegative(Duration duration, String name) {
        if (duration.isNegative()) {
            throw new IllegalArgumentException(name + " should not be negative");
        }
    }

    private static void requireSum(Collection<Integer> counts, int expected, String name) {
        if (counts.stream().mapToInt(Integer::intValue).sum() != expected) {
            throw new IllegalArgumentException(name + " should add up to the incidence count");
        }
    }
}
