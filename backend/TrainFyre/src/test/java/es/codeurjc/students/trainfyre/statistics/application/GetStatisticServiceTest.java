package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.service.GetStatisticService;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetStatisticServiceTest {

    private static final StatisticKey KEY = new StatisticKey(
            new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001")),
            Granularity.MONTH,
            LocalDate.of(2026, 3, 1));

    @Mock
    private StatisticPort statisticPort;
    private GetStatisticUseCase getStatisticUseCase;

    @BeforeEach
    void setUp() {
        getStatisticUseCase = new GetStatisticService(statisticPort);
    }

    @Test
    void shouldReturnTheStatisticWithTheKey() {
        Statistic statistic = new Statistic(KEY, anIncidenceMetrics().build());
        when(statisticPort.findById(KEY, Statistic.class)).thenReturn(statistic);

        Statistic found = getStatisticUseCase.execute(new GetStatisticQuery(KEY));

        assertThat(found).isEqualTo(statistic);
    }

    @Test
    void shouldThrowNoSuchElementExceptionWhenThereIsNoStatisticWithTheKey() {
        when(statisticPort.findById(KEY, Statistic.class)).thenThrow(new NoSuchElementException());

        assertThatThrownBy(() -> getStatisticUseCase.execute(new GetStatisticQuery(KEY)))
                .isInstanceOf(NoSuchElementException.class);
    }
}
