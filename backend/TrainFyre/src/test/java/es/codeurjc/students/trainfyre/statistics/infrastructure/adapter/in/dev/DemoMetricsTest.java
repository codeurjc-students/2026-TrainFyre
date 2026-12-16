package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class DemoMetricsTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final StatisticTarget MAP = new MapTarget(MAP_ID);
    private static final LocalDate FIRST = LocalDate.of(2025, 1, 1);

    private static List<StatisticKey> monthlyKeys(StatisticTarget target, int months) {
        return IntStream.range(0, months).mapToObj(index -> new StatisticKey(target, Granularity.MONTH, FIRST.plusMonths(index))).toList();
    }

    @Test
    void shouldGiveTheSameMetricsToTheSameKey() {
        StatisticKey key = new StatisticKey(MAP, Granularity.MONTH, FIRST);

        assertThat(DemoMetrics.of(key)).isEqualTo(DemoMetrics.of(key));
    }

    @Test
    void shouldGiveDifferentMetricsToDifferentPeriods() {
        List<IncidenceMetrics> metrics = monthlyKeys(MAP, 12).stream().map(DemoMetrics::of).distinct().toList();

        assertThat(metrics).hasSizeGreaterThan(8);
    }

    @Test
    void shouldObeyEveryRuleOfTheMetricsForAnyTargetAndGranularity() {
        for (Granularity granularity : Granularity.values()) {
            for (StatisticTarget target : List.of(MAP, new LineTarget(MAP_ID, 7L), new LineTarget(MAP_ID, 8L))) {
                IntStream.range(0, 40).forEach(index -> {
                    IncidenceMetrics metrics = DemoMetrics.of(new StatisticKey(target, granularity, FIRST.plusDays(index * 9L)));

                    assertThat(metrics.longestIncidence()).isLessThanOrEqualTo(metrics.affectedTime());
                    assertThat(metrics.affectedTime()).isLessThanOrEqualTo(metrics.totalDuration());
                    assertThat(metrics.lastingIncidenceCount()).isLessThanOrEqualTo(metrics.incidenceCount());
                    assertThat(metrics.countByStartHour().stream().mapToInt(Integer::intValue).sum()).isEqualTo(metrics.lastingIncidenceCount());
                });
            }
        }
    }

    @Test
    void shouldLeaveSomePeriodsOfALineWithoutIncidencesAndOthersWith() {
        List<IncidenceMetrics> metrics = monthlyKeys(new LineTarget(MAP_ID, 3L), 60).stream().map(DemoMetrics::of).toList();

        assertThat(metrics).anyMatch(each -> each.incidenceCount() == 0);
        assertThat(metrics).anyMatch(each -> each.incidenceCount() > 0);
    }

    @Test
    void shouldGiveALineFewerIncidencesThanTheWholeMapOnAverage() {
        double map = monthlyKeys(MAP, 60).stream().mapToInt(key -> DemoMetrics.of(key).incidenceCount()).average().orElseThrow();
        double line = monthlyKeys(new LineTarget(MAP_ID, 3L), 60).stream().mapToInt(key -> DemoMetrics.of(key).incidenceCount()).average().orElseThrow();

        assertThat(line).isLessThan(map);
    }

    @Test
    void shouldGiveLongerPeriodsMoreIncidencesOnAverage() {
        double week = averageOf(Granularity.WEEK);
        double month = averageOf(Granularity.MONTH);
        double year = averageOf(Granularity.YEAR);

        assertThat(week).isLessThan(month);
        assertThat(month).isLessThan(year);
    }

    private static double averageOf(Granularity granularity) {
        return IntStream.range(0, 60)
                .mapToObj(index -> new StatisticKey(MAP, granularity, FIRST.plusDays(index * 17L)))
                .mapToInt(key -> DemoMetrics.of(key).incidenceCount())
                .average().orElseThrow();
    }
}
