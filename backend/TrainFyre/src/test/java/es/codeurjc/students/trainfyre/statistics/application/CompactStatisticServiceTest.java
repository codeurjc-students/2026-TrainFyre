package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.CompactStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CompactStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.service.CompactStatisticService;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompactStatisticServiceTest {

    private static final StatisticTarget TARGET = new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final StatisticKey MARCH = new StatisticKey(TARGET, Granularity.MONTH, LocalDate.of(2026, 3, 1));

    @Mock
    private StatisticPort statisticPort;
    private CompactStatisticUseCase compactStatisticUseCase;

    @BeforeEach
    void setUp() {
        compactStatisticUseCase = new CompactStatisticService(statisticPort);
    }

    @ParameterizedTest(name = "{0} is built from {1} between {2} and {3}")
    @MethodSource("periodsAndTheirChildren")
    void shouldLookForTheChildrenOfTheSourceGranularityInsideTheParentPeriod(
            StatisticKey parentKey, Granularity childGranularity, LocalDate from, LocalDate to) {
        Statistic child = new Statistic(new StatisticKey(TARGET, childGranularity, from), anIncidenceMetrics().build());
        when(statisticPort.findAllByTargetAndGranularityBetween(TARGET, childGranularity, from, to)).thenReturn(List.of(child));

        compactStatisticUseCase.execute(new CompactStatisticCommand(parentKey));

        verify(statisticPort).findAllByTargetAndGranularityBetween(TARGET, childGranularity, from, to);
    }

    static Stream<Arguments> periodsAndTheirChildren() {
        return Stream.of(
                Arguments.of(new StatisticKey(TARGET, Granularity.WEEK, LocalDate.of(2026, 3, 16)), Granularity.DAY,
                        LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 22)),
                Arguments.of(MARCH, Granularity.DAY, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)),
                Arguments.of(new StatisticKey(TARGET, Granularity.YEAR, LocalDate.of(2026, 1, 1)), Granularity.MONTH,
                        LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
    }

    @Test
    void shouldSaveAndReturnTheStatisticMadeOfTheChildren() {
        List<Statistic> days = List.of(
                new Statistic(new StatisticKey(TARGET, Granularity.DAY, LocalDate.of(2026, 3, 1)), anIncidenceMetrics().build()),
                new Statistic(new StatisticKey(TARGET, Granularity.DAY, LocalDate.of(2026, 3, 9)),
                        anIncidenceMetrics().withLastingIncidenceCount(3).build()));
        when(statisticPort.findAllByTargetAndGranularityBetween(TARGET, Granularity.DAY, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(days);

        Statistic compacted = compactStatisticUseCase.execute(new CompactStatisticCommand(MARCH));

        ArgumentCaptor<Statistic> captor = ArgumentCaptor.forClass(Statistic.class);
        verify(statisticPort).save(captor.capture());
        assertThat(captor.getValue()).isEqualTo(Statistic.compact(MARCH, days));
        assertThat(compacted).isEqualTo(captor.getValue());
    }

    @Test
    void shouldNotSaveAnythingWhenThereAreNoChildren() {
        when(statisticPort.findAllByTargetAndGranularityBetween(any(), any(), any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> compactStatisticUseCase.execute(new CompactStatisticCommand(MARCH)))
                .isInstanceOf(IllegalArgumentException.class);

        verify(statisticPort).findAllByTargetAndGranularityBetween(any(), any(), any(), any());
        verifyNoMoreInteractions(statisticPort);
    }

    @Test
    void shouldNotUseThePortWhenThePeriodIsADay() {
        StatisticKey day = new StatisticKey(TARGET, Granularity.DAY, LocalDate.of(2026, 3, 18));

        assertThatThrownBy(() -> compactStatisticUseCase.execute(new CompactStatisticCommand(day)))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(statisticPort);
    }

    @Test
    void shouldThrowStatisticAlreadyExistsExceptionWhenThePeriodIsAlreadyStored() {
        Statistic child = new Statistic(new StatisticKey(TARGET, Granularity.DAY, LocalDate.of(2026, 3, 1)), anIncidenceMetrics().build());
        when(statisticPort.findAllByTargetAndGranularityBetween(any(), any(), any(), any())).thenReturn(List.of(child));
        doThrow(new StatisticAlreadyExistsException("already stored")).when(statisticPort).save(any());

        assertThatThrownBy(() -> compactStatisticUseCase.execute(new CompactStatisticCommand(MARCH)))
                .isInstanceOf(StatisticAlreadyExistsException.class);
    }
}
