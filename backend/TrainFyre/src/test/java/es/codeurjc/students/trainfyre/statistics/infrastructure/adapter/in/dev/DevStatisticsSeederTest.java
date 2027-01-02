package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.statistics.application.port.in.CreateStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevStatisticsSeederTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC);
    private static final TransportMapSynchronized EVENT = new TransportMapSynchronized(
            MAP_ID, "emt-madrid", "madrid", "Madrid", ZoneId.of("Europe/Madrid"), List.of(new SynchronizedLine(1L, "027", "027"), new SynchronizedLine(2L, "044", "044")));
    private static final StatisticKey FIRST_MAP_DAY = new StatisticKey(new MapTarget(MAP_ID), Granularity.DAY, LocalDate.of(2026, 11, 1));
    /** From the first day of November to the last one that the cycle does not review, 8 December. */
    private static final int DAYS = 38;
    private static final int PERIODS = 3 * (DAYS + DevStatisticsSeeder.MONTHS + DevStatisticsSeeder.WEEKS + DevStatisticsSeeder.YEARS);

    @Mock
    private CreateStatisticUseCase createStatisticUseCase;
    @Mock
    private StatisticPort statisticPort;
    private DevStatisticsSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new DevStatisticsSeeder(createStatisticUseCase, statisticPort, CLOCK);
    }

    private List<StatisticKey> createdKeys(int times) {
        ArgumentCaptor<CreateStatisticCommand> captor = ArgumentCaptor.forClass(CreateStatisticCommand.class);
        verify(createStatisticUseCase, times(times)).execute(captor.capture());
        return captor.getAllValues().stream().map(CreateStatisticCommand::key).toList();
    }

    @Test
    void shouldCreateTheLastDaysMonthsWeeksAndYearOfTheMapAndEachLine() {
        seeder.onTransportMapSynchronized(EVENT);

        List<StatisticKey> keys = createdKeys(PERIODS);
        assertThat(keys).contains(
                FIRST_MAP_DAY,
                new StatisticKey(new LineTarget(MAP_ID, 1L), Granularity.DAY, LocalDate.of(2026, 12, 8)),
                new StatisticKey(new MapTarget(MAP_ID), Granularity.MONTH, LocalDate.of(2026, 11, 1)),
                new StatisticKey(new MapTarget(MAP_ID), Granularity.MONTH, LocalDate.of(2025, 12, 1)),
                new StatisticKey(new LineTarget(MAP_ID, 2L), Granularity.WEEK, LocalDate.of(2026, 12, 7)),
                new StatisticKey(new LineTarget(MAP_ID, 1L), Granularity.YEAR, LocalDate.of(2025, 1, 1)));
        assertThat(keys).doesNotHaveDuplicates();
        assertThat(keys).as("the days that the cycle computes from the real incidences")
                .noneMatch(key -> key.granularity() == Granularity.DAY && key.periodStart().isAfter(LocalDate.of(2026, 12, 8)));
    }

    @Test
    void shouldGiveEachStatisticTheDemoMetricsOfItsKey() {
        seeder.onTransportMapSynchronized(EVENT);

        ArgumentCaptor<CreateStatisticCommand> captor = ArgumentCaptor.forClass(CreateStatisticCommand.class);
        verify(createStatisticUseCase, times(PERIODS)).execute(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(command -> assertThat(command.metrics()).isEqualTo(DemoMetrics.of(command.key())));
    }

    @Test
    void shouldCreateNothingWhenTheMapAlreadyHasTheFirstOfTheDays() {
        when(statisticPort.existsByKey(FIRST_MAP_DAY)).thenReturn(true);

        seeder.onTransportMapSynchronized(EVENT);

        verify(createStatisticUseCase, never()).execute(any(CreateStatisticCommand.class));
    }

    @Test
    void shouldLeaveAsTheyAreTheStatisticsThatAlreadyExist() {
        StatisticKey stored = new StatisticKey(new LineTarget(MAP_ID, 1L), Granularity.MONTH, LocalDate.of(2026, 10, 1));
        when(statisticPort.existsByKey(any(StatisticKey.class))).thenAnswer(call -> call.getArgument(0).equals(stored));

        seeder.onTransportMapSynchronized(EVENT);

        assertThat(createdKeys(PERIODS - 1)).doesNotContain(stored);
    }

    @Test
    void shouldCountTheDaysInTheZoneOfTheMap() {
        Clock lateAtNight = Clock.fixed(Instant.parse("2026-11-30T23:30:00Z"), ZoneOffset.UTC);
        DevStatisticsSeeder atNight = new DevStatisticsSeeder(createStatisticUseCase, statisticPort, lateAtNight);

        atNight.onTransportMapSynchronized(EVENT);

        assertThat(createdKeys(3 * (23 + DevStatisticsSeeder.MONTHS + DevStatisticsSeeder.WEEKS + DevStatisticsSeeder.YEARS))).contains(new StatisticKey(new MapTarget(MAP_ID), Granularity.MONTH, LocalDate.of(2026, 11, 1)));
    }
}
