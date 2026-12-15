package es.codeurjc.students.trainfyre.statistics;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics.DAYS_PER_WEEK;
import static es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics.HOURS_PER_DAY;

/**
 * Builds valid metrics: 5 incidences, 4 of them lasting, and counters that add up. The collections are mutable and
 * new on each call, so a test can change them after building to check that the metrics keep their own copies.
 */
public class IncidenceMetricsTestBuilder {

    private int incidenceCount = 5;
    private Map<Severity, Integer> countBySeverity = defaultCountBySeverity();
    private Map<Cause, Integer> countByCause = defaultCountByCause();
    private List<Integer> countByStartHour = defaultCountByStartHour();
    private List<Integer> countByWeekday = defaultCountByWeekday();
    private int lastingIncidenceCount = 4;
    private Duration totalDuration = Duration.ofMinutes(120);
    private Duration longestIncidence = Duration.ofMinutes(60);
    private Duration affectedTime = Duration.ofMinutes(90);

    public static IncidenceMetricsTestBuilder anIncidenceMetrics() {
        return new IncidenceMetricsTestBuilder();
    }

    public IncidenceMetricsTestBuilder withIncidenceCount(int incidenceCount) {
        this.incidenceCount = incidenceCount;
        return this;
    }

    public IncidenceMetricsTestBuilder withCountBySeverity(Map<Severity, Integer> countBySeverity) {
        this.countBySeverity = countBySeverity;
        return this;
    }

    public IncidenceMetricsTestBuilder withCountByCause(Map<Cause, Integer> countByCause) {
        this.countByCause = countByCause;
        return this;
    }

    public IncidenceMetricsTestBuilder withCountByStartHour(List<Integer> countByStartHour) {
        this.countByStartHour = countByStartHour;
        return this;
    }

    public IncidenceMetricsTestBuilder withCountByWeekday(List<Integer> countByWeekday) {
        this.countByWeekday = countByWeekday;
        return this;
    }

    public IncidenceMetricsTestBuilder withLastingIncidenceCount(int lastingIncidenceCount) {
        this.lastingIncidenceCount = lastingIncidenceCount;
        return this;
    }

    public IncidenceMetricsTestBuilder withTotalDuration(Duration totalDuration) {
        this.totalDuration = totalDuration;
        return this;
    }

    public IncidenceMetricsTestBuilder withLongestIncidence(Duration longestIncidence) {
        this.longestIncidence = longestIncidence;
        return this;
    }

    public IncidenceMetricsTestBuilder withAffectedTime(Duration affectedTime) {
        this.affectedTime = affectedTime;
        return this;
    }

    public IncidenceMetrics build() {
        return new IncidenceMetrics(incidenceCount, countBySeverity, countByCause, countByStartHour, countByWeekday,
                lastingIncidenceCount, totalDuration, longestIncidence, affectedTime);
    }

    /** Every severity with a count; they add up to 5. */
    public static Map<Severity, Integer> defaultCountBySeverity() {
        Map<Severity, Integer> counts = zeroed(Severity.values());
        counts.put(Severity.HIGH, 1);
        counts.put(Severity.MODERATE, 2);
        counts.put(Severity.LOW, 1);
        counts.put(Severity.INFORMATIONAL, 1);
        return counts;
    }

    /** Every cause with a count; they add up to 5. */
    public static Map<Cause, Integer> defaultCountByCause() {
        Map<Cause, Integer> counts = zeroed(Cause.values());
        counts.put(Cause.WEATHER, 1);
        counts.put(Cause.MAINTENANCE, 1);
        counts.put(Cause.TECHNICAL_PROBLEM, 2);
        counts.put(Cause.STRIKE, 1);
        return counts;
    }

    /** 24 hours; they add up to 4, because an incidence with no duration does not count in an hour. */
    public static List<Integer> defaultCountByStartHour() {
        List<Integer> counts = zeroedList(HOURS_PER_DAY);
        counts.set(8, 1);
        counts.set(9, 1);
        counts.set(18, 1);
        counts.set(19, 1);
        return counts;
    }

    /** 7 days, starting on Monday; they add up to 4. */
    public static List<Integer> defaultCountByWeekday() {
        List<Integer> counts = zeroedList(DAYS_PER_WEEK);
        counts.set(0, 2);
        counts.set(4, 2);
        return counts;
    }

    private static <K> Map<K, Integer> zeroed(K[] keys) {
        Map<K, Integer> counts = new HashMap<>();
        for (K key : keys) {
            counts.put(key, 0);
        }
        return counts;
    }

    private static List<Integer> zeroedList(int size) {
        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            counts.add(0);
        }
        return counts;
    }
}
