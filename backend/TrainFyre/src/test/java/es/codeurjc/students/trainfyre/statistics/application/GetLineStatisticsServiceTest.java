package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetLineStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLineStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.service.GetLineStatisticsService;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetLineStatisticsServiceTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final LocalDate DAY = LocalDate.of(2026, 3, 18);

    @Mock
    private StatisticPort statisticPort;
    private GetLineStatisticsUseCase getLineStatisticsUseCase;

    @BeforeEach
    void setUp() {
        getLineStatisticsUseCase = new GetLineStatisticsService(statisticPort);
    }

    @Test
    void shouldReturnTheStatisticsOfTheLinesOfTheMapForThePeriod() {
        List<Statistic> statistics = List.of(
                new Statistic(new StatisticKey(new LineTarget(MAP_ID, 1L), Granularity.MONTH, DAY), anIncidenceMetrics().build()),
                new Statistic(new StatisticKey(new LineTarget(MAP_ID, 2L), Granularity.MONTH, DAY), anIncidenceMetrics().build()));
        when(statisticPort.findAllLinesOfMap(MAP_ID, Granularity.MONTH, DAY)).thenReturn(statistics);

        List<Statistic> found = getLineStatisticsUseCase.execute(new GetLineStatisticsQuery(MAP_ID, Granularity.MONTH, DAY));

        assertThat(found).isEqualTo(statistics);
    }

    @Test
    void shouldReturnAnEmptyListWhenThereAreNoStatisticsForThePeriod() {
        when(statisticPort.findAllLinesOfMap(MAP_ID, Granularity.YEAR, DAY)).thenReturn(List.of());

        assertThat(getLineStatisticsUseCase.execute(new GetLineStatisticsQuery(MAP_ID, Granularity.YEAR, DAY))).isEmpty();
    }
}
