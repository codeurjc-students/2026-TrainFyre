package es.codeurjc.students.trainfyre;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTripsUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledCall;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.domain.TripCancelled;
import es.codeurjc.students.trainfyre.ingest.domain.TripPosition;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus;
import es.codeurjc.students.trainfyre.statistics.application.port.in.DeleteIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetPunctualityUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.DeleteIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetPunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Punctuality;
import es.codeurjc.students.trainfyre.statistics.domain.PunctualityReport;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import es.codeurjc.students.trainfyre.trips.application.port.in.CloseServiceDaysUseCase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.IncidenceReportedTestBuilder.anIncidenceReported;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aLine;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aNetworkMapReported;
import static es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder.aTimetableReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Five weeks of a network with a clock that the test moves forward, for what only shows after several days: what is deleted,
 * what is kept instead, and the scores. Each train does something known, so what the application says is compared with it.
 */
@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop",
        "trainfyre.trips.closing.initial-delay=P1D", "trainfyre.statistics.cycle.initial-delay=P1D"})
@Import({PostgresTestConfiguration.class, SimulatedWeeksIntegrationTest.ClockConfiguration.class})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SimulatedWeeksIntegrationTest {

    /** To come, because Hibernate writes when a row was saved with the real clock and it should not be after the simulated one. */
    private static final LocalDate MONDAY = LocalDate.of(2035, 1, 1);
    private static final LocalDate WEDNESDAY = MONDAY.plusDays(2);
    private static final int SIMULATED_DAYS = 37;
    private static final int DAYS_WITH_TRAINS = 7;
    private static final int HOURS_BETWEEN_CYCLES = 12;

    private static final DataSource TRAINS = new DataSource("renfe", "10");
    private static final DataSource BUSES = new DataSource("emt-madrid", "madrid");
    private static final List<String> TRAIN_LINES = List.of("C1", "C4", "C5");
    private static final String BUS_LINE = "027";
    private static final int FIRST_HOUR = 6;
    private static final int TRIPS = 12;
    private static final Duration LENGTH = Duration.ofMinutes(30);
    private static final Duration BETWEEN_READINGS = Duration.ofSeconds(20);

    private static final String CUT = "cut";
    private static final String DISMISSED = "dismissed";
    private static final Instant CUT_STARTS = at(WEDNESDAY, 9).plusSeconds(1800);
    private static final Instant CUT_SOLVED = at(WEDNESDAY, 12);
    private static final Instant LAST_REPORT_OF_THE_DISMISSED = at(MONDAY.plusDays(4), 12);

    private static final MovingClock CLOCK = new MovingClock(at(MONDAY, 0));

    @Autowired
    private ReportNetworkMapUseCase reportNetworkMapUseCase;
    @Autowired
    private ReportTimetableUseCase reportTimetableUseCase;
    @Autowired
    private ReportTripsUseCase reportTripsUseCase;
    @Autowired
    private ReportIncidenceUseCase reportIncidenceUseCase;
    @Autowired
    private DeleteIncidenceUseCase deleteIncidenceUseCase;
    @Autowired
    private CloseServiceDaysUseCase closeServiceDaysUseCase;
    @Autowired
    private RunStatisticsCycleUseCase runStatisticsCycleUseCase;
    @Autowired
    private GetPunctualityUseCase getPunctualityUseCase;
    @Autowired
    private GetStatisticUseCase getStatisticUseCase;
    @Autowired
    private TrackedMapPort trackedMapPort;
    @Autowired
    private IncidencePort incidencePort;
    @Autowired
    private LineServiceDayPort lineServiceDayPort;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** What was stored after each cycle. */
    private final NavigableMap<Instant, LocalDate> oldestTrainDay = new TreeMap<>();
    private final NavigableMap<Instant, LocalDate> oldestBusDay = new TreeMap<>();
    private final NavigableMap<Instant, Boolean> cutStored = new TreeMap<>();
    private final NavigableMap<Instant, Boolean> dismissedStored = new TreeMap<>();
    /** The days of the lines the morning after, when each trip is still kept. */
    private final Map<LineServiceDayId, LineServiceDay> detailedDays = new HashMap<>();
    private final Map<LineServiceDayId, Punctuality> punctualityTheDayAfter = new HashMap<>();

    /** What a train does. The ones that nobody sees have no delay, and neither do the cancelled ones. */
    private record Run(String id, Instant departure, boolean cancelled, Duration delay) {

        /** Half a minute more than each limit, so that the time between two readings does not change what is counted. */
        private static final int[] MINUTES_LATE = {0, 1, 4, 2, 7, 0, 12, 20};
        private static final int KINDS = MINUTES_LATE.length + 2;

        static Run of(String line, LocalDate day, int number) {
            int kind = Math.floorMod(line.hashCode() + day.getDayOfYear() * 3 + number * 7, KINDS);
            Duration delay = kind < MINUTES_LATE.length ? Duration.ofMinutes(MINUTES_LATE[kind]).plusSeconds(30) : null;

            return new Run(line + "-" + number, at(day, FIRST_HOUR + number).plusSeconds(600), kind == MINUTES_LATE.length, delay);
        }

        boolean isOnTime() {
            return delay != null && delay.compareTo(Duration.ofMinutes(5)) <= 0;
        }

        boolean metTheCut() {
            return !cancelled && departure.isBefore(CUT_SOLVED) && departure.plus(LENGTH).isAfter(CUT_STARTS);
        }

        ScheduledTrip planned() {
            return new ScheduledTrip(id, null, List.of(call("A", departure), call("B", departure.plusSeconds(900)), call("C", departure.plus(LENGTH))));
        }

        private static ScheduledCall call(String stop, Instant at) {
            return new ScheduledCall(stop, at, at);
        }

        Map<Instant, TripReport> readings() {
            if (cancelled) return Map.of(departure, new TripCancelled(id));
            if (delay == null) return Map.of();

            Instant arrival = departure.plus(LENGTH).plus(delay);
            return Map.of(
                    departure, new TripPosition(id, VehicleStatus.STOPPED, "A", null, null),
                    arrival.minus(BETWEEN_READINGS), new TripPosition(id, VehicleStatus.IN_TRANSIT, "C", null, null),
                    arrival, new TripPosition(id, VehicleStatus.STOPPED, "C", null, null));
        }
    }

    private static Instant at(LocalDate day, int hour) {
        return day.atStartOfDay(ZoneOffset.UTC).plusHours(hour).toInstant();
    }

    private static List<Run> runsOf(String line, LocalDate day) {
        return IntStream.range(0, TRIPS).mapToObj(number -> Run.of(line, day, number)).toList();
    }

    private static List<LocalDate> daysWithTrains() {
        return MONDAY.datesUntil(MONDAY.plusDays(DAYS_WITH_TRAINS)).toList();
    }

    private static LineServiceDayId idOf(String line, LocalDate day) {
        return new LineServiceDayId(new LineSource(TRAINS, line), day);
    }

    private static Stream<LineServiceDayId> allTheDaysOfTheTrains() {
        return daysWithTrains().stream().flatMap(day -> TRAIN_LINES.stream().map(line -> idOf(line, day)));
    }

    @BeforeAll
    void simulate() {
        reportNetworkMapUseCase.execute(aNetworkMapReported().withProvider(TRAINS.provider()).withExternalId(TRAINS.externalId())
                .withLines(TRAIN_LINES.stream().map(line -> aLine(line, line, "Line " + line)).toList()).build());
        reportNetworkMapUseCase.execute(aNetworkMapReported().build());

        for (LocalDate day : MONDAY.datesUntil(MONDAY.plusDays(SIMULATED_DAYS)).toList()) {
            NavigableMap<Instant, List<Runnable>> events = new TreeMap<>();
            if (day.isBefore(MONDAY.plusDays(DAYS_WITH_TRAINS))) planTheService(day, events);
            planTheIncidences(day, events);
            IntStream.iterate(0, hour -> hour < 24, hour -> hour + HOURS_BETWEEN_CYCLES)
                    .forEach(hour -> plan(events, at(day, hour).plusSeconds(1), this::runTheCycles));

            events.forEach((instant, actions) -> {
                CLOCK.now = instant;
                actions.forEach(Runnable::run);
            });
        }
    }

    private static void plan(Map<Instant, List<Runnable>> events, Instant at, Runnable action) {
        events.computeIfAbsent(at, instant -> new ArrayList<>()).add(action);
    }

    private void planTheService(LocalDate day, Map<Instant, List<Runnable>> events) {
        Map<Instant, List<TripReport>> readings = new TreeMap<>();
        for (String line : TRAIN_LINES) {
            List<Run> runs = runsOf(line, day);
            plan(events, at(day, 0), () -> reportTimetableUseCase.execute(aTimetableReported().withLineExternalId(line).withServiceDate(day)
                    .withImportedAt(CLOCK.now).withTrips(runs.stream().map(Run::planned).toList()).build()));
            runs.forEach(run -> run.readings().forEach((at, report) -> readings.computeIfAbsent(at, instant -> new ArrayList<>()).add(report)));
        }
        readings.forEach((at, reports) -> plan(events, at, () -> reportTripsUseCase.execute(
                new TripsReported(TRAINS.provider(), TRAINS.externalId(), at, reports))));
        plan(events, at(day, 0), () -> reportTimetableUseCase.execute(aTimetableReported().withProvider(BUSES.provider())
                .withMapExternalId(BUSES.externalId()).withLineExternalId(BUS_LINE).withServiceDate(day).withImportedAt(CLOCK.now)
                .withTrips(runsOf(BUS_LINE, day).stream().map(Run::planned).toList()).withoutKeepingItsDetail().build()));
    }

    /** One that is solved with the same id, and one that an administrator deletes while it is still reported. */
    private void planTheIncidences(LocalDate day, Map<Instant, List<Runnable>> events) {
        if (day.equals(WEDNESDAY)) {
            Stream.iterate(CUT_STARTS, at -> at.isBefore(CUT_SOLVED), at -> at.plusSeconds(600))
                    .forEach(at -> plan(events, at, () -> report(CUT, Severity.HIGH)));
            plan(events, CUT_SOLVED, () -> report(CUT, Severity.INFORMATIONAL));
        }
        IntStream.range(0, 24).mapToObj(hour -> at(day, hour)).filter(at -> !at.isAfter(LAST_REPORT_OF_THE_DISMISSED))
                .forEach(at -> plan(events, at, () -> report(DISMISSED, Severity.LOW)));
        if (day.equals(MONDAY)) {
            plan(events, at(day, 2), () -> deleteIncidenceUseCase.execute(new DeleteIncidenceCommand(stored(DISMISSED).getId())));
        }
    }

    private void report(String externalId, Severity severity) {
        Instant start = externalId.equals(CUT) ? CUT_STARTS : at(MONDAY, 0);

        reportIncidenceUseCase.execute(anIncidenceReported().withProvider(TRAINS.provider()).withExternalId(externalId)
                .withAffectedNetwork(new AffectedNetwork(TRAINS.externalId(), List.of("C1")))
                .withOccurrence(new Occurrence(start.atZone(ZoneId.of("Europe/Madrid")), Duration.between(start, CLOCK.now.plusSeconds(7200)), true))
                .withClassification(new Classification(severity, Cause.OTHER)).build());
    }

    private void runTheCycles() {
        Instant now = CLOCK.now;
        closeServiceDaysUseCase.execute(now);
        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(now));

        oldestDayOf(TRAINS).forEach(day -> oldestTrainDay.put(now, day));
        oldestDayOf(BUSES).forEach(day -> oldestBusDay.put(now, day));
        cutStored.put(now, incidencePort.findByExternalId(TRAINS.provider(), CUT).isPresent());
        dismissedStored.put(now, incidencePort.findByExternalId(TRAINS.provider(), DISMISSED).isPresent());

        LocalDate yesterday = LocalDate.ofInstant(now, ZoneOffset.UTC).minusDays(1);
        TRAIN_LINES.stream().map(line -> idOf(line, yesterday)).forEach(id -> lineServiceDayPort.findById(id).ifPresent(day -> {
            detailedDays.put(id, day);
            punctualityTheDayAfter.put(id, punctualityOf(targetOf(id.line().externalId()), Granularity.DAY, yesterday));
        }));
    }

    private Stream<LocalDate> oldestDayOf(DataSource map) {
        return jdbcTemplate.queryForList("SELECT service_date FROM trip WHERE provider = ? ORDER BY service_date LIMIT 1", LocalDate.class, map.provider()).stream();
    }

    private Incidence stored(String externalId) {
        return incidencePort.findByExternalId(TRAINS.provider(), externalId).orElseThrow();
    }

    private StatisticTarget targetOf(String line) {
        TrackedMap map = trackedMapPort.findActiveBySource(TRAINS).orElseThrow();

        return new LineTarget(map.mapId(), map.lineIdOf(line).orElseThrow());
    }

    private Punctuality punctualityOf(StatisticTarget target, Granularity granularity, LocalDate start) {
        PunctualityReport report = getPunctualityUseCase.execute(new GetPunctualityQuery(new StatisticKey(target, granularity, start), CLOCK.now));

        return report.whole();
    }

    private static void assertSaysWhatTheTrainsDid(Punctuality punctuality, List<Run> runs) {
        int cancelled = (int) runs.stream().filter(Run::cancelled).count();
        int arrived = (int) runs.stream().filter(run -> run.delay() != null).count();
        int onTime = (int) runs.stream().filter(Run::isOnTime).count();
        int affected = (int) runs.stream().filter(run -> run.id().startsWith("C1-") && run.metTheCut()).count();
        int onTimePercentage = onTime * 100 / (cancelled + arrived);
        int servicePercentage = (2 * runs.size() - 2 * cancelled - affected) * 100 / (2 * runs.size());

        assertThat(punctuality.trips()).isEqualTo(runs.size());
        assertThat(punctuality.cancelled()).isEqualTo(cancelled);
        assertThat(punctuality.known()).isEqualTo(cancelled + arrived);
        assertThat(punctuality.onTime()).isEqualTo(onTime);
        assertThat(punctuality.onTimePercentage()).hasValue(onTimePercentage);
        assertThat(punctuality.servicePercentage()).hasValue(servicePercentage);
        assertThat(punctuality.reliability()).hasValue((onTimePercentage + servicePercentage) / 2);
    }

    @Test
    void shouldGiveEachTrainTheDelayThatItHad() {
        assertThat(detailedDays.keySet()).containsExactlyInAnyOrderElementsOf(allTheDaysOfTheTrains().toList());

        detailedDays.forEach((id, day) -> runsOf(id.line().externalId(), id.serviceDate()).forEach(run ->
                assertThat(day.getTrips()).filteredOn(trip -> trip.tripExternalId().equals(run.id())).singleElement().satisfies(trip -> {
                    assertThat(trip.cancelled()).isEqualTo(run.cancelled());
                    if (run.delay() == null) assertThat(trip.finalDelay()).isNull();
                    else assertThat(trip.finalDelay().delay()).isCloseTo(run.delay(), BETWEEN_READINGS);
                })));
    }

    @Test
    void shouldCountInThePunctualityOfADayWhatItsTrainsDidOneByOne() {
        allTheDaysOfTheTrains().forEach(id ->
                assertSaysWhatTheTrainsDid(punctualityTheDayAfter.get(id), runsOf(id.line().externalId(), id.serviceDate())));
    }

    @Test
    void shouldKeepThePunctualityOfADayWhenTheDetailOfItsTripsIsDeleted() {
        assertThat(lineServiceDayPort.findAllOpenIds()).isEmpty();
        allTheDaysOfTheTrains().forEach(id -> {
            assertThat(lineServiceDayPort.findById(id).orElseThrow().getTrips()).isEmpty();
            assertThat(punctualityOf(targetOf(id.line().externalId()), Granularity.DAY, id.serviceDate())).isEqualTo(punctualityTheDayAfter.get(id));
        });
    }

    @Test
    void shouldGiveAScoreToAWholeWeekOfEachLineAndOfTheMap() {
        Map<String, List<Run>> runs = new HashMap<>();
        allTheDaysOfTheTrains().forEach(id -> runs.computeIfAbsent(id.line().externalId(), line -> new ArrayList<>())
                .addAll(runsOf(id.line().externalId(), id.serviceDate())));

        runs.forEach((line, week) -> assertSaysWhatTheTrainsDid(punctualityOf(targetOf(line), Granularity.WEEK, MONDAY), week));
        assertSaysWhatTheTrainsDid(
                punctualityOf(new MapTarget(trackedMapPort.findActiveBySource(TRAINS).orElseThrow().mapId()), Granularity.WEEK, MONDAY),
                runs.values().stream().flatMap(List::stream).toList());
    }

    @Test
    void shouldDeleteTheTripsOfTheTrainsAfterSevenDaysAndTheOnesOfTheBusesTheDayAfter() {
        oldestTrainDay.forEach((now, oldest) -> assertThat(oldest).isEqualTo(latest(MONDAY, LocalDate.ofInstant(now, ZoneOffset.UTC).minusDays(7))));
        oldestBusDay.forEach((now, oldest) -> assertThat(oldest).isEqualTo(LocalDate.ofInstant(now, ZoneOffset.UTC)));
        assertThat(oldestTrainDay.lastKey()).isEqualTo(at(MONDAY.plusDays(DAYS_WITH_TRAINS + 6L), 12).plusSeconds(1));
        assertThat(oldestBusDay.lastKey()).isEqualTo(at(MONDAY.plusDays(DAYS_WITH_TRAINS - 1L), 12).plusSeconds(1));
    }

    private static LocalDate latest(LocalDate one, LocalDate other) {
        return one.isAfter(other) ? one : other;
    }

    @Test
    void shouldCountAsAffectedOnlyTheTrainsBeforeAnIncidenceIsReportedAsSolved() {
        long met = runsOf("C1", WEDNESDAY).stream().filter(Run::metTheCut).count();

        assertThat(detailedDays.get(idOf("C1", WEDNESDAY)).getTrips()).filteredOn(trip -> trip.affectedBy() != null && !trip.cancelled())
                .hasSize((int) met)
                .allSatisfy(trip -> assertThat(trip.departure()).isBefore(CUT_SOLVED));
        assertThat(met).isPositive();
    }

    @Test
    void shouldDeleteAnIncidenceOnceItsDayIsOnlyInTheStatistics() {
        assertThat(cutStored.get(at(WEDNESDAY.plusDays(7), 12).plusSeconds(1))).isTrue();
        assertThat(cutStored.lastEntry().getValue()).isFalse();
        assertThat(getStatisticUseCase.execute(new GetStatisticQuery(new StatisticKey(targetOf("C1"), Granularity.DAY, WEDNESDAY)))
                .metrics().countBySeverity()).containsEntry(es.codeurjc.students.trainfyre.statistics.domain.Severity.HIGH, 1);
    }

    @Test
    void shouldDeleteADismissedIncidenceThirtyDaysAfterItsLastReport() {
        Instant deletion = LAST_REPORT_OF_THE_DISMISSED.plus(Duration.ofDays(30));
        Instant firstWithoutIt = dismissedStored.entrySet().stream().filter(entry -> !entry.getValue() && entry.getKey().isAfter(at(MONDAY, 2)))
                .map(Map.Entry::getKey).findFirst().orElseThrow();

        assertThat(firstWithoutIt).isCloseTo(deletion, within(Duration.ofHours(HOURS_BETWEEN_CYCLES).plusSeconds(1)));
    }

    @TestConfiguration
    static class ClockConfiguration {

        @Bean
        @Primary
        Clock movingClock() {
            return CLOCK;
        }
    }

    private static final class MovingClock extends Clock {

        private Instant now;

        private MovingClock(Instant now) {
            this.now = now;
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
