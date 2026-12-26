package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticRangeUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticRangeQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.service.GetStatisticRangeService;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetStatisticRangeServiceTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final GetStatisticRangeQuery QUERY = new GetStatisticRangeQuery(MAP_ID);

    @Mock
    private StatisticPort statisticPort;
    private GetStatisticRangeUseCase getStatisticRangeUseCase;

    @BeforeEach
    void setUp() {
        getStatisticRangeUseCase = new GetStatisticRangeService(statisticPort);
    }

    @Test
    void shouldReturnTheFirstAndTheLastDayWithStatisticsOfTheMap() {
        StatisticRange range = new StatisticRange(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 25));
        when(statisticPort.findDaysOfMap(MAP_ID)).thenReturn(Optional.of(range));

        assertThat(getStatisticRangeUseCase.execute(QUERY)).isEqualTo(range);
    }

    @Test
    void shouldThrowNoSuchElementExceptionWhenTheMapHasNoStatisticsYet() {
        when(statisticPort.findDaysOfMap(MAP_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> getStatisticRangeUseCase.execute(QUERY)).isInstanceOf(NoSuchElementException.class);
    }
}
