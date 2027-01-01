package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.in.AssessServiceDaysUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.CompactStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GenerateDayStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CompactStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.GenerateDayStatisticsCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.application.service.RunStatisticsCycleService;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RunStatisticsCycleServiceTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final ZoneId CANARY = ZoneId.of("Atlantic/Canary");
    private static final TrackedMap MAP = TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID,
            List.of(new TrackedLine(1L, "C1", "C1"), new TrackedLine(2L, "C2", "C2")));
    private static final StatisticTarget MAP_TARGET = new MapTarget(MAP_ID);
    private static final StatisticTarget FIRST_LINE = new LineTarget(MAP_ID, 1L);
    private static final StatisticTarget SECOND_LINE = new LineTarget(MAP_ID, 2L);
    private static final Instant MONDAY = Instant.parse("2026-03-23T09:00:00Z");
    private static final Instant NEW_YEAR_WEEK = Instant.parse("2026-01-05T09:00:00Z");

    @Mock
    private TrackedMapPort trackedMapPort;
    @Mock
    private StatisticPort statisticPort;
    @Mock
    private IncidencePort incidencePort;
    @Mock
    private GenerateDayStatisticsUseCase generateDayStatisticsUseCase;
    @Mock
    private CompactStatisticUseCase compactStatisticUseCase;
    @Mock
    private AssessServiceDaysUseCase assessServiceDaysUseCase;
    private RunStatisticsCycleUseCase runStatisticsCycleUseCase;

    @BeforeEach
    void setUp() {
        runStatisticsCycleUseCase = new RunStatisticsCycleService(
                trackedMapPort, statisticPort, incidencePort, generateDayStatisticsUseCase, compactStatisticUseCase, assessServiceDaysUseCase);
        lenient().when(generateDayStatisticsUseCase.execute(any(GenerateDayStatisticsCommand.class))).thenReturn(0);
        lenient().when(assessServiceDaysUseCase.execute(any())).thenReturn(Optional.empty());
    }

    private void givenMaps(TrackedMap... maps) {
        when(trackedMapPort.findAllActive()).thenReturn(List.of(maps));
    }

    /** The days and months of every target, but no week, month or year that is over on the first Monday of the year. */
    private void givenStoredChildren() {
        givenTargetsBetween(Granularity.DAY, "2025-12-29", "2026-01-04", MAP_TARGET, FIRST_LINE, SECOND_LINE);
        givenTargetsBetween(Granularity.DAY, "2025-12-01", "2025-12-31", MAP_TARGET, FIRST_LINE, SECOND_LINE);
        givenTargetsBetween(Granularity.MONTH, "2025-01-01", "2025-12-31", MAP_TARGET, FIRST_LINE, SECOND_LINE);
    }

    private void givenTargetsBetween(Granularity granularity, String from, String to, StatisticTarget... targets) {
        lenient().when(statisticPort.findTargetsBetween(MAP_ID, granularity, LocalDate.parse(from), LocalDate.parse(to)))
                .thenReturn(Set.of(targets));
    }

    private List<GenerateDayStatisticsCommand> generatedDays(int times) {
        ArgumentCaptor<GenerateDayStatisticsCommand> captor = ArgumentCaptor.forClass(GenerateDayStatisticsCommand.class);
        verify(generateDayStatisticsUseCase, times(times)).execute(captor.capture());
        return captor.getAllValues();
    }

    private List<StatisticKey> compactedKeys(int times) {
        ArgumentCaptor<CompactStatisticCommand> captor = ArgumentCaptor.forClass(CompactStatisticCommand.class);
        verify(compactStatisticUseCase, times(times)).execute(captor.capture());
        return captor.getAllValues().stream().map(CompactStatisticCommand::parentKey).toList();
    }

    @Test
    void shouldGenerateTheSevenDaysBeforeTodayOfEveryActiveMap() {
        givenMaps(MAP);

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        assertThat(generatedDays(7)).containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, 7)
                .mapToObj(back -> new GenerateDayStatisticsCommand(MAP_ID, LocalDate.of(2026, 3, 23).minusDays(back))).toList());
    }

    @Test
    void shouldDecideWhichDaysAreOverInTheZoneOfEachMap() {
        TrackedMap canary = TrackedMap.of(OTHER_MAP_ID, new DataSource("renfe", "canarias"), CANARY, List.of());
        givenMaps(MAP, canary);
        Instant instant = Instant.parse("2026-03-22T23:30:00Z");

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(instant));

        List<GenerateDayStatisticsCommand> commands = generatedDays(14);
        assertThat(commands).contains(
                new GenerateDayStatisticsCommand(MAP_ID, LocalDate.of(2026, 3, 22)),
                new GenerateDayStatisticsCommand(OTHER_MAP_ID, LocalDate.of(2026, 3, 21)));
        assertThat(commands).doesNotContain(
                new GenerateDayStatisticsCommand(MAP_ID, LocalDate.of(2026, 3, 23)),
                new GenerateDayStatisticsCommand(OTHER_MAP_ID, LocalDate.of(2026, 3, 22)));
    }

    @Test
    void shouldReturnHowManyStatisticsWereStored() {
        givenMaps(MAP);
        when(generateDayStatisticsUseCase.execute(any(GenerateDayStatisticsCommand.class))).thenReturn(3);

        Integer stored = runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        assertThat(stored).isEqualTo(21);
    }

    @Test
    void shouldCompactTheLastWeekMonthAndYearThatAreOverForTheMapAndEachLine() {
        givenMaps(MAP);
        givenStoredChildren();

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(NEW_YEAR_WEEK));

        List<StatisticKey> expected = Stream.of(MAP_TARGET, FIRST_LINE, SECOND_LINE).flatMap(target -> Stream.of(
                new StatisticKey(target, Granularity.WEEK, LocalDate.of(2025, 12, 29)),
                new StatisticKey(target, Granularity.MONTH, LocalDate.of(2025, 12, 1)),
                new StatisticKey(target, Granularity.YEAR, LocalDate.of(2025, 1, 1)))).toList();
        assertThat(compactedKeys(9)).containsExactlyInAnyOrderElementsOf(expected);
    }


    @ParameterizedTest(name = "on {0} the last {1} that is over starts on {2}")
    @MethodSource("lastPeriodsThatAreOver")
    void shouldCompactOnlyThePeriodsThatAreAlreadyOver(String today, Granularity granularity, String start) {
        givenMaps(TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of()));
        when(statisticPort.findTargetsBetween(any(), any(), any(), any()))
                .thenAnswer(call -> call.getArgument(2).equals(call.getArgument(3)) ? Set.of() : Set.of(MAP_TARGET));

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(Instant.parse(today + "T09:00:00Z")));

        assertThat(compactedKeys(3)).contains(new StatisticKey(MAP_TARGET, granularity, LocalDate.parse(start)));
    }

    static Stream<Arguments> lastPeriodsThatAreOver() {
        return Stream.of(
                Arguments.of("2026-03-23", Granularity.WEEK, "2026-03-16"),
                Arguments.of("2026-03-22", Granularity.WEEK, "2026-03-09"),
                Arguments.of("2026-04-01", Granularity.MONTH, "2026-03-01"),
                Arguments.of("2026-03-31", Granularity.MONTH, "2026-02-01"),
                Arguments.of("2026-01-01", Granularity.YEAR, "2025-01-01"),
                Arguments.of("2025-12-31", Granularity.YEAR, "2024-01-01"));
    }

    @Test
    void shouldCompactOnlyWhatIsNotStoredAndHasChildren() {
        givenMaps(MAP);
        givenTargetsBetween(Granularity.WEEK, "2025-12-29", "2025-12-29", MAP_TARGET);
        givenTargetsBetween(Granularity.DAY, "2025-12-29", "2026-01-04", MAP_TARGET, FIRST_LINE);

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(NEW_YEAR_WEEK));

        assertThat(compactedKeys(1)).containsExactly(new StatisticKey(FIRST_LINE, Granularity.WEEK, LocalDate.of(2025, 12, 29)));
    }

    @Test
    void shouldAskForThePeriodsOfTheWholeMapAtOnceInsteadOfForEachLine() {
        givenMaps(MAP);
        givenStoredChildren();

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(NEW_YEAR_WEEK));

        verify(statisticPort, times(6)).findTargetsBetween(any(), any(), any(), any());
        verify(statisticPort, never()).existsByKey(any(StatisticKey.class));
    }

    @Test
    void shouldGoOnWithTheOtherMapsWhenOneFails() {
        TrackedMap other = TrackedMap.of(OTHER_MAP_ID, new DataSource("metro", "madrid"), MADRID, List.of());
        givenMaps(MAP, other);
        when(generateDayStatisticsUseCase.execute(any(GenerateDayStatisticsCommand.class))).thenAnswer(call ->
                ((GenerateDayStatisticsCommand) call.getArgument(0)).mapId().equals(MAP_ID)
                        ? failWith("the map failed") : 1);

        Integer stored = runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        assertThat(stored).isEqualTo(7);
        assertThat(generatedDays(8)).extracting(GenerateDayStatisticsCommand::mapId).contains(OTHER_MAP_ID);
    }

    @Test
    void shouldGenerateTheOlderDaysThatAreMissingSinceTheFirstStoredOneAfterALongStop() {
        givenMaps(TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of()));
        when(statisticPort.findAllByTargetAndGranularityBetween(any(), any(), any(), any())).thenReturn(List.of());
        when(statisticPort.findAllByTargetAndGranularityBetween(
                MAP_TARGET, Granularity.DAY, LocalDate.of(2026, 2, 20), LocalDate.of(2026, 3, 15)))
                .thenReturn(List.of(aDay(LocalDate.of(2026, 3, 11)), aDay(LocalDate.of(2026, 3, 13))));

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        assertThat(generatedDays(10)).extracting(GenerateDayStatisticsCommand::day).contains(
                LocalDate.of(2026, 3, 12), LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 16));
    }

    private static Statistic aDay(LocalDate day) {
        return new Statistic(new StatisticKey(MAP_TARGET, Granularity.DAY, day), anIncidenceMetrics().build());
    }

    @Test
    void shouldDeleteTheIncidencesThatEndedBeforeTheReviewedDaysAndAreNoLongerReportedOnceEverythingIsGenerated() {
        givenMaps(MAP);

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        InOrder order = inOrder(generateDayStatisticsUseCase, incidencePort);
        order.verify(generateDayStatisticsUseCase, times(7)).execute(any(GenerateDayStatisticsCommand.class));
        order.verify(incidencePort).deleteEndedAndNotReportedSince(MONDAY.minus(Duration.ofDays(8)), MONDAY.minus(Duration.ofDays(2)));
    }

    @ParameterizedTest(name = "if the trips of {0} can still change, the incidences that ended before {1} are deleted")
    @CsvSource({"2026-03-16, 2026-03-15T09:00:00Z", "2026-03-10, 2026-03-09T10:00:00Z"})
    void shouldKeepTheIncidencesThatTheTripsOfAnOpenDayNeedInAnyZone(LocalDate oldestOpenDay, Instant end) {
        givenMaps(MAP);
        when(assessServiceDaysUseCase.execute(MONDAY)).thenReturn(Optional.of(oldestOpenDay));

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        InOrder order = inOrder(assessServiceDaysUseCase, incidencePort);
        order.verify(assessServiceDaysUseCase).execute(MONDAY);
        order.verify(incidencePort).deleteEndedAndNotReportedSince(end, MONDAY.minus(Duration.ofDays(2)));
    }

    @Test
    void shouldGenerateTheStatisticsButNotDeleteAnythingWhenTheTripsCannotBeAssessed() {
        givenMaps(MAP);
        when(assessServiceDaysUseCase.execute(MONDAY)).thenThrow(new IllegalStateException("the database is down"));

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        generatedDays(7);
        verifyNoInteractions(incidencePort);
    }

    @Test
    void shouldDeleteTheDismissedIncidencesThatTheirProviderHasNotReportedForThirtyDays() {
        givenMaps(MAP);

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        verify(incidencePort).deleteDismissedAndNotReportedSince(MONDAY.minus(Duration.ofDays(30)));
    }

    @Test
    void shouldNotDeleteAnyIncidenceWhenTheStatisticsOfAMapFailed() {
        givenMaps(MAP);
        when(generateDayStatisticsUseCase.execute(any(GenerateDayStatisticsCommand.class))).thenThrow(new IllegalStateException("failed"));

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        verifyNoInteractions(incidencePort);
    }

    @Test
    void shouldDoNothingWhenThereAreNoActiveMaps() {
        givenMaps();

        Integer stored = runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        assertThat(stored).isZero();
        verifyNoInteractions(incidencePort);
    }

    private static Integer failWith(String message) {
        throw new IllegalStateException(message);
    }
}
