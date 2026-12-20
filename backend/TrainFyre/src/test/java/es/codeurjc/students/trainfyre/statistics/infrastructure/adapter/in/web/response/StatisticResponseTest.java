package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;

class StatisticResponseTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final IncidenceMetrics METRICS = anIncidenceMetrics().build();

    @Test
    void shouldExposeAMapStatisticWithoutALineId() {
        Statistic statistic = new Statistic(
                new StatisticKey(new MapTarget(MAP_ID), Granularity.MONTH, LocalDate.of(2026, 3, 18)), METRICS);

        assertThat(StatisticResponse.from(statistic)).isEqualTo(new StatisticResponse(
                MAP_ID, null, Granularity.MONTH, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                IncidenceMetricsResponse.from(METRICS)));
    }

    @Test
    void shouldExposeALineStatisticWithItsLineId() {
        Statistic statistic = new Statistic(
                new StatisticKey(new LineTarget(MAP_ID, 7L), Granularity.DAY, LocalDate.of(2026, 3, 18)), METRICS);

        StatisticResponse response = StatisticResponse.from(statistic);

        assertThat(response.mapId()).isEqualTo(MAP_ID);
        assertThat(response.lineId()).isEqualTo(7L);
    }

    @ParameterizedTest(name = "{0} of {1} goes from {2} to {3}")
    @MethodSource("periods")
    void shouldExposeTheFirstAndLastDayOfThePeriod(Granularity granularity, LocalDate day, LocalDate first, LocalDate last) {
        Statistic statistic = new Statistic(new StatisticKey(new MapTarget(MAP_ID), granularity, day), METRICS);

        StatisticResponse response = StatisticResponse.from(statistic);

        assertThat(response.periodStart()).isEqualTo(first);
        assertThat(response.periodEnd()).isEqualTo(last);
    }

    static Stream<Arguments> periods() {
        return Stream.of(
                Arguments.of(Granularity.DAY, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 18)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 22)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)),
                Arguments.of(Granularity.YEAR, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
    }
}
