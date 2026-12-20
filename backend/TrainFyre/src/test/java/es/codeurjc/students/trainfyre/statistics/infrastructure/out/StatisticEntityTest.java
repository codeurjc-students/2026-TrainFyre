package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.StatisticEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;

class StatisticEntityTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final LocalDate MARCH_FIRST = LocalDate.of(2026, 3, 1);

    @ParameterizedTest(name = "{0}")
    @MethodSource("statistics")
    void shouldGiveBackTheSameStatisticWhenRebuiltFromTheEntity(String name, Statistic statistic) {
        StatisticEntity entity = new StatisticEntity(statistic);

        assertThat(entity.toDomain()).isEqualTo(statistic);
    }

    static Stream<Arguments> statistics() {
        return Stream.of(
                Arguments.of("a whole map in a day", statisticOf(new MapTarget(MAP_ID), Granularity.DAY)),
                Arguments.of("a whole map in a month", statisticOf(new MapTarget(MAP_ID), Granularity.MONTH)),
                Arguments.of("a line in a week", statisticOf(new LineTarget(MAP_ID, 7L), Granularity.WEEK)),
                Arguments.of("a line in a year", statisticOf(new LineTarget(MAP_ID, 7L), Granularity.YEAR)),
                Arguments.of("the line with id 0, which is not the whole map", statisticOf(new LineTarget(MAP_ID, 0L), Granularity.DAY)));
    }

    @Test
    void shouldKeepEveryMetricWhenRebuiltFromTheEntity() {
        Statistic statistic = new Statistic(
                new StatisticKey(new MapTarget(MAP_ID), Granularity.MONTH, MARCH_FIRST),
                anIncidenceMetrics().build());

        Statistic rebuilt = new StatisticEntity(statistic).toDomain();

        assertThat(rebuilt.metrics().countBySeverity()).isEqualTo(statistic.metrics().countBySeverity());
        assertThat(rebuilt.metrics().countByCause()).isEqualTo(statistic.metrics().countByCause());
        assertThat(rebuilt.metrics().countByStartHour()).isEqualTo(statistic.metrics().countByStartHour());
        assertThat(rebuilt.metrics().countByWeekday()).isEqualTo(statistic.metrics().countByWeekday());
        assertThat(rebuilt.metrics().totalDuration()).isEqualTo(statistic.metrics().totalDuration());
    }

    @Test
    void shouldGiveTheSameKeyToTheEntityWhenTheStatisticIsTheSame() {
        Statistic statistic = statisticOf(new LineTarget(MAP_ID, 7L), Granularity.MONTH);

        assertThat(new StatisticEntity(statistic).getId()).isEqualTo(new StatisticEntity(statistic).getId());
    }

    @Test
    void shouldAlwaysBeNewBecauseStatisticsAreOnlyInserted() {
        assertThat(new StatisticEntity(statisticOf(new MapTarget(MAP_ID), Granularity.DAY)).isNew()).isTrue();
    }

    private static Statistic statisticOf(StatisticTarget target, Granularity granularity) {
        return new Statistic(new StatisticKey(target, granularity, MARCH_FIRST), anIncidenceMetrics().build());
    }
}
