package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.CreateStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.service.CreateStatisticService;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CreateStatisticServiceTest {

    private static final StatisticKey KEY = new StatisticKey(
            new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001")),
            Granularity.DAY,
            LocalDate.of(2026, 3, 18));
    private static final IncidenceMetrics METRICS = anIncidenceMetrics().build();

    @Mock
    private StatisticPort statisticPort;
    private CreateStatisticUseCase createStatisticUseCase;

    @BeforeEach
    void setUp() {
        createStatisticUseCase = new CreateStatisticService(statisticPort);
    }

    @Test
    void shouldSaveAStatisticWithTheKeyAndTheMetricsOfTheCommand() {
        createStatisticUseCase.execute(new CreateStatisticCommand(KEY, METRICS));

        ArgumentCaptor<Statistic> captor = ArgumentCaptor.forClass(Statistic.class);
        verify(statisticPort).save(captor.capture());
        assertThat(captor.getValue().key()).isEqualTo(KEY);
        assertThat(captor.getValue().metrics()).isEqualTo(METRICS);
    }

    @Test
    void shouldReturnTheSavedStatistic() {
        Statistic created = createStatisticUseCase.execute(new CreateStatisticCommand(KEY, METRICS));

        ArgumentCaptor<Statistic> captor = ArgumentCaptor.forClass(Statistic.class);
        verify(statisticPort).save(captor.capture());
        assertThat(created).isEqualTo(captor.getValue());
    }

    @Test
    void shouldThrowStatisticAlreadyExistsExceptionWhenTheKeyIsAlreadyStored() {
        doThrow(new StatisticAlreadyExistsException("already stored")).when(statisticPort).save(any());

        assertThatThrownBy(() -> createStatisticUseCase.execute(new CreateStatisticCommand(KEY, METRICS)))
                .isInstanceOf(StatisticAlreadyExistsException.class);
    }
}
