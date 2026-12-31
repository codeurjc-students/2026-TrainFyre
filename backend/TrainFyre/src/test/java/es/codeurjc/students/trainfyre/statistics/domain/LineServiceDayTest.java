package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aLineServiceDay;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineServiceDayTest {

    private static final Instant NOW = Instant.parse("2026-12-28T12:00:00Z");
    private static final ServedTrip EARLY = aTrip("T1", "2026-12-28T07:10:00Z");
    private static final ServedTrip LATE = aTrip("T2", "2026-12-28T10:00:00Z");

    private static ReportedIncidence incidence(Severity severity, String start, Duration duration) {
        return new ReportedIncidence(new IncidenceDetails(
                new AffectedNetwork("renfe", "10", List.of("C5")), new Occurrence(ZonedDateTime.parse(start), duration),
                new Description("Avería", "Avería en Atocha"), new Classification(severity, Cause.OTHER), "ext"), null);
    }

    private static ReportedIncidence allDay(Severity severity) {
        return incidence(severity, "2026-12-28T00:00:00Z", Duration.ofDays(1));
    }

    private static List<Severity> severitiesOf(LineServiceDay day) {
        return day.getTrips().stream().map(ServedTrip::affectedBy).toList();
    }

    @Test
    void shouldReplaceItsTripsAndKeepTheSeverityOfTheOnesThatStay() {
        LineServiceDay day = aLineServiceDay().withTrips(EARLY).build();
        day.assess(List.of(allDay(Severity.HIGH)), NOW);
        ServedTrip delayed = ServedTrip.of("T1", EARLY.departure(), EARLY.arrival(), false, 0, Duration.ofMinutes(4), false);

        assertThat(day.synchronizeWith(List.of(delayed, LATE))).isTrue();

        assertThat(day.getTrips()).containsExactly(delayed.affectedBy(Severity.HIGH), LATE);
    }

    @Test
    void shouldTellThatNothingChangesWhenTheTripsAreTheSame() {
        LineServiceDay day = aLineServiceDay().withTrips(EARLY).build();
        day.assess(List.of(allDay(Severity.HIGH)), NOW);

        assertThat(day.synchronizeWith(List.of(EARLY))).isFalse();
    }

    @Test
    void shouldMarkEachTripWithTheHighestSeverityThatAffectsIt() {
        LineServiceDay day = aLineServiceDay().withTrips(EARLY, LATE).build();

        boolean changed = day.assess(List.of(
                allDay(Severity.LOW), incidence(Severity.CRITICAL, "2026-12-28T07:20:00Z", Duration.ofMinutes(5)),
                allDay(Severity.MODERATE)), NOW);

        assertThat(changed).isTrue();
        assertThat(severitiesOf(day)).containsExactly(Severity.CRITICAL, Severity.MODERATE);
    }

    @Test
    void shouldRemoveTheSeverityWhenTheIncidenceDoesNotExistAnyMore() {
        LineServiceDay day = aLineServiceDay().withTrips(EARLY).build();
        day.assess(List.of(allDay(Severity.HIGH)), NOW);

        assertThat(day.assess(List.of(allDay(Severity.HIGH)), NOW)).isFalse();
        assertThat(day.assess(List.of(), NOW)).isTrue();
        assertThat(severitiesOf(day)).containsExactly((Severity) null);
    }

    @Test
    void shouldReplaceTheTripsByTheSummaryOfEachHourWhenItIsCompacted() {
        Duration length = Duration.ofMinutes(30);
        Instant seven = Instant.parse("2026-12-28T07:00:00Z");
        Instant nine = Instant.parse("2026-12-28T09:00:00Z");
        LineServiceDay day = aLineServiceDay().withTrips(
                ServedTrip.of("T1", nine, nine.plus(length), false, 0, null, false),
                ServedTrip.of("T2", seven, seven.plus(length), false, 2, Duration.ofMinutes(4), false),
                ServedTrip.of("T3", seven.plusSeconds(1200), seven.plus(length), true, 0, null, false),
                ServedTrip.of("T4", seven.plusSeconds(3599), nine, false, 0, Duration.ofMinutes(-2), true),
                ServedTrip.of("T5", nine.plusSeconds(60), nine.plus(length), true, 0, null, false)).build();
        day.assess(List.of(incidence(Severity.HIGH, "2026-12-28T07:00:00Z", Duration.ofMinutes(25))), NOW);

        day.compact();

        assertThat(day.isCompacted()).isTrue();
        assertThat(day.getTrips()).isEmpty();
        assertThat(day.getHours()).containsExactly(
                new ServiceHour(seven, 3, 1, 0, 1, Map.of(Severity.HIGH, 2),
                        Map.of(DelayBand.UP_TO_3, 1, DelayBand.UP_TO_5, 1), 1,
                        Map.of(DelayBand.UP_TO_3, Duration.ZERO, DelayBand.UP_TO_5, Duration.ofMinutes(4))),
                new ServiceHour(nine, 2, 1, 1, 0, Map.of(), Map.of(), 0, Map.of()));
    }

    static Stream<Arguments> tripsOfADay() {
        Instant departure = EARLY.departure();
        return Stream.of(
                Arguments.of("none", List.of(), false),
                Arguments.of("some that nobody saw", List.of(EARLY, LATE), false),
                Arguments.of("one whose delay is known", List.of(EARLY, ServedTrip.of("T3", departure, LATE.departure(), false, 0, Duration.ZERO, false)), true),
                Arguments.of("a cancelled one", List.of(EARLY, ServedTrip.of("T3", departure, LATE.departure(), true, 0, null, false)), true));
    }

    @ParameterizedTest(name = "{0}: {2}")
    @MethodSource("tripsOfADay")
    void shouldTellWhetherItIsKnownHowAnyOfItsTripsWentCompactedOrNot(String scenario, List<ServedTrip> trips, boolean known) {
        LineServiceDay day = aLineServiceDay().withTrips(trips.toArray(ServedTrip[]::new)).build();
        assertThat(day.hasKnownTrips()).isEqualTo(known);

        day.compact();

        assertThat(day.hasKnownTrips()).isEqualTo(known);
    }

    @Test
    void shouldGiveTheSameSummaryOfEachHourBeforeAndAfterItIsCompacted() {
        LineServiceDay day = aLineServiceDay().withTrips(LATE, EARLY).build();
        List<ServiceHour> before = day.hourlySummary();

        day.compact();

        assertThat(before).hasSize(2).isEqualTo(day.hourlySummary());
    }

    @Test
    void shouldNotChangeAnyMoreOnceItIsCompacted() {
        LineServiceDay day = aLineServiceDay().withTrips(EARLY).build();
        day.compact();
        List<ServiceHour> hours = day.getHours();

        assertThat(day.synchronizeWith(List.of(EARLY, LATE))).isFalse();
        assertThat(day.assess(List.of(allDay(Severity.HIGH)), NOW)).isFalse();
        day.compact();

        assertThat(day.getTrips()).isEmpty();
        assertThat(day.getHours()).isEqualTo(hours);
    }

    @Test
    void shouldKeepADayWithoutServiceAlsoWhenItIsCompacted() {
        LineServiceDay day = aLineServiceDay().build();

        day.compact();

        assertThat(day.isCompacted()).isTrue();
        assertThat(day.getHours()).isEmpty();
    }

    static Stream<Executable> nullValues() {
        return Stream.of(
                () -> LineServiceDay.of(null),
                () -> LineServiceDay.reconstitute(null, 0L, false, List.of(), List.of()),
                () -> LineServiceDay.reconstitute(C5_ON_MONDAY, null, false, List.of(), List.of()),
                () -> new LineServiceDayId(null, "10", "C5", MONDAY),
                () -> new LineServiceDayId("renfe", null, "C5", MONDAY),
                () -> new LineServiceDayId("renfe", "10", null, MONDAY),
                () -> new LineServiceDayId("renfe", "10", "C5", null));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepOnlyTheTripsThatHaveLeftOrAreCancelledWhenItsLineIsWithdrawn() {
        ServedTrip cancelled = ServedTrip.of("T3", LATE.departure(), LATE.arrival(), true, 0, null, false);
        LineServiceDay day = aLineServiceDay().withTrips(EARLY, LATE, cancelled).build();

        assertThat(day.withdraw(Instant.parse("2026-12-28T09:00:00Z"))).isTrue();
        assertThat(day.getTrips()).containsExactly(EARLY, cancelled);

        assertThat(day.withdraw(Instant.parse("2026-12-28T09:00:00Z"))).isFalse();
    }
}
