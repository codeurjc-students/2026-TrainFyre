package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GenerateDayStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.GenerateDayStatisticsCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.application.service.GenerateDayStatisticsService;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetricsCalculator;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerateDayStatisticsServiceTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final LocalDate DAY = LocalDate.of(2026, 3, 18);
    private static final ZonedDateTime END_OF_DAY = ZonedDateTime.of(2026, 3, 19, 0, 0, 0, 0, MADRID);
    private static final TrackedMap MAP = TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID,
            List.of(new TrackedLine(1L, "C1", "C1"), new TrackedLine(2L, "C2", "C2")));
    private static final StatisticKey MAP_KEY = new StatisticKey(new MapTarget(MAP_ID), Granularity.DAY, DAY);
    private static final StatisticKey FIRST_LINE_KEY = new StatisticKey(new LineTarget(MAP_ID, 1L), Granularity.DAY, DAY);
    private static final StatisticKey SECOND_LINE_KEY = new StatisticKey(new LineTarget(MAP_ID, 2L), Granularity.DAY, DAY);

    @Mock
    private TrackedMapPort trackedMapPort;
    @Mock
    private IncidencePort incidencePort;
    @Mock
    private StatisticPort statisticPort;
    private GenerateDayStatisticsUseCase generateDayStatisticsUseCase;

    @BeforeEach
    void setUp() {
        generateDayStatisticsUseCase = new GenerateDayStatisticsService(trackedMapPort, incidencePort, statisticPort);
    }

    private static Incidence incidence(String externalId, String start, int minutes, String... lines) {
        return anIncidence().withExternalId(externalId)
                .withAffectedNetwork(new AffectedNetwork(new DataSource("renfe", "madrid"), List.of(lines)))
                .withOccurrence(new Occurrence(ZonedDateTime.parse(start), Duration.ofMinutes(minutes)))
                .build();
    }

    private void givenIncidences(Incidence... incidences) {
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(MAP));
        when(incidencePort.findAllByMapStartingBefore(new DataSource("renfe", "madrid"), END_OF_DAY)).thenReturn(
                Arrays.stream(incidences).map(incidence -> new ReportedIncidence(incidence.getIncidenceDetails(), null)).toList());
    }

    private void givenStored(StatisticKey... keys) {
        when(statisticPort.findTargetsBetween(MAP_ID, Granularity.DAY, DAY, DAY))
                .thenReturn(Arrays.stream(keys).map(StatisticKey::target).collect(Collectors.toSet()));
    }

    private List<Statistic> savedStatistics(int times) {
        ArgumentCaptor<Statistic> captor = ArgumentCaptor.forClass(Statistic.class);
        verify(statisticPort, times(times)).save(captor.capture());
        return captor.getAllValues();
    }

    private static IncidenceMetrics metricsOf(Incidence... incidences) {
        return IncidenceMetricsCalculator.calculate(
                Arrays.stream(incidences).map(Incidence::getIncidenceDetails).toList(), DAY, MADRID);
    }

    @Test
    void shouldAskForTheIncidencesOfTheMapThatStartBeforeTheEndOfTheDayInItsZone() {
        givenIncidences();

        generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        verify(incidencePort).findAllByMapStartingBefore(new DataSource("renfe", "madrid"), END_OF_DAY);
    }

    @Test
    void shouldStoreOneStatisticForTheMapAndOneForEachLineAndReturnHowManyWereStored() {
        givenIncidences();

        Integer stored = generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        assertThat(stored).isEqualTo(3);
        assertThat(savedStatistics(3)).extracting(Statistic::key).containsExactlyInAnyOrder(MAP_KEY, FIRST_LINE_KEY, SECOND_LINE_KEY);
    }

    @Test
    void shouldStoreStatisticsWithoutIncidencesWhenNothingHappened() {
        givenIncidences();

        generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        assertThat(savedStatistics(3)).extracting(Statistic::metrics).containsOnly(IncidenceMetrics.empty());
    }

    @Test
    void shouldCountEveryIncidenceOfTheMapOnceInTheStatisticOfTheMap() {
        Incidence both = incidence("a", "2026-03-18T10:00:00+01:00", 60, "C1", "C2");
        Incidence first = incidence("b", "2026-03-18T12:00:00+01:00", 30, "C1");
        givenIncidences(both, first);

        generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        assertThat(metricsOf(savedStatistics(3), MAP_KEY)).isEqualTo(metricsOf(both, first));
        assertThat(metricsOf(savedStatistics(3), MAP_KEY).incidenceCount()).isEqualTo(2);
    }

    @Test
    void shouldCountAnIncidenceInEachLineItAffects() {
        Incidence both = incidence("a", "2026-03-18T10:00:00+01:00", 60, "C1", "C2");
        Incidence first = incidence("b", "2026-03-18T12:00:00+01:00", 30, "C1");
        givenIncidences(both, first);

        generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        assertThat(metricsOf(savedStatistics(3), FIRST_LINE_KEY)).isEqualTo(metricsOf(both, first));
        assertThat(metricsOf(savedStatistics(3), SECOND_LINE_KEY)).isEqualTo(metricsOf(both));
    }

    @Test
    void shouldKeepTheIncidencesOfLinesThatAreNotTrackedInTheStatisticOfTheMapOnly() {
        Incidence unknownLine = incidence("a", "2026-03-18T10:00:00+01:00", 60, "C9");
        givenIncidences(unknownLine);

        generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        assertThat(metricsOf(savedStatistics(3), MAP_KEY).incidenceCount()).isEqualTo(1);
        assertThat(metricsOf(savedStatistics(3), FIRST_LINE_KEY).incidenceCount()).isZero();
        assertThat(metricsOf(savedStatistics(3), SECOND_LINE_KEY).incidenceCount()).isZero();
    }

    @Test
    void shouldLeaveAsTheyAreTheStatisticsThatAlreadyExistAndStoreTheOthers() {
        givenIncidences();
        givenStored(MAP_KEY, SECOND_LINE_KEY);

        Integer stored = generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        assertThat(stored).isEqualTo(1);
        assertThat(savedStatistics(1)).extracting(Statistic::key).containsExactly(FIRST_LINE_KEY);
    }

    @Test
    void shouldReadNoIncidenceWhenEveryStatisticOfTheDayAlreadyExists() {
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(MAP));
        givenStored(MAP_KEY, FIRST_LINE_KEY, SECOND_LINE_KEY);

        Integer stored = generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        assertThat(stored).isZero();
        verifyNoInteractions(incidencePort);
    }

    @Test
    void shouldStoreOnlyTheMapStatisticWhenTheMapHasNoLines() {
        TrackedMap withoutLines = TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of());
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(withoutLines));
        when(incidencePort.findAllByMapStartingBefore(new DataSource("renfe", "madrid"), END_OF_DAY)).thenReturn(List.of());

        Integer stored = generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY));

        assertThat(stored).isEqualTo(1);
        assertThat(savedStatistics(1)).extracting(Statistic::key).containsExactly(MAP_KEY);
    }

    @Test
    void shouldThrowNoSuchElementExceptionAndStoreNothingWhenTheMapIsNotTracked() {
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY)))
                .isInstanceOf(java.util.NoSuchElementException.class);

        verifyNoInteractions(incidencePort, statisticPort);
    }

    @Test
    void shouldThrowNoSuchElementExceptionAndStoreNothingWhenTheMapWasRemoved() {
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(MAP.removed()));

        assertThatThrownBy(() -> generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(MAP_ID, DAY)))
                .isInstanceOf(java.util.NoSuchElementException.class);

        verify(statisticPort, never()).save(any(Statistic.class));
    }

    private static IncidenceMetrics metricsOf(List<Statistic> statistics, StatisticKey key) {
        return statistics.stream().filter(statistic -> statistic.key().equals(key)).findFirst().orElseThrow().metrics();
    }
}
