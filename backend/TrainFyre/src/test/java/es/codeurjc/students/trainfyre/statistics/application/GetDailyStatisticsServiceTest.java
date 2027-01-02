package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetDailyStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetDailyStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.service.GetDailyStatisticsService;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetDailyStatisticsServiceTest {

    private static final StatisticTarget MAP = new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final StatisticTarget LINE = new LineTarget(UUID.fromString("00000000-0000-0000-0000-000000000001"), 7L);

    @Mock
    private StatisticPort statisticPort;
    private GetDailyStatisticsUseCase getDailyStatistics;

    @BeforeEach
    void setUp() {
        getDailyStatistics = new GetDailyStatisticsService(statisticPort);
    }

    private static Statistic dayOf(StatisticTarget target, int day) {
        return new Statistic(new StatisticKey(target, Granularity.DAY, LocalDate.of(2026, 2, day)), anIncidenceMetrics().build());
    }

    private static GetDailyStatisticsQuery of(StatisticTarget target, Granularity granularity) {
        return new GetDailyStatisticsQuery(new StatisticKey(target, granularity, LocalDate.of(2026, 2, 18)));
    }

    @Test
    void shouldReturnTheDaysOfTheWholePeriodFromTheFirstToTheLast() {
        when(statisticPort.findAllByTargetAndGranularityBetween(MAP, Granularity.DAY, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
                .thenReturn(List.of(dayOf(MAP, 20), dayOf(MAP, 3), dayOf(MAP, 28)));

        assertThat(getDailyStatistics.execute(of(MAP, Granularity.MONTH)))
                .containsExactly(dayOf(MAP, 3), dayOf(MAP, 20), dayOf(MAP, 28));
    }

    @Test
    void shouldReturnTheDaysOfALineInAWeekThatStartsOnMonday() {
        when(statisticPort.findAllByTargetAndGranularityBetween(LINE, Granularity.DAY, LocalDate.of(2026, 2, 16), LocalDate.of(2026, 2, 22)))
                .thenReturn(List.of(dayOf(LINE, 16)));

        assertThat(getDailyStatistics.execute(of(LINE, Granularity.WEEK))).containsExactly(dayOf(LINE, 16));
    }

    @Test
    void shouldReturnAnEmptyListWhenNoDayOfThePeriodHasAStatistic() {
        when(statisticPort.findAllByTargetAndGranularityBetween(MAP, Granularity.DAY, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
                .thenReturn(List.of());

        assertThat(getDailyStatistics.execute(of(MAP, Granularity.MONTH))).isEmpty();
    }

    @Test
    void shouldRejectAQueryWithoutPeriod() {
        assertThatThrownBy(() -> new GetDailyStatisticsQuery(null)).isInstanceOf(NullPointerException.class);
    }
}
