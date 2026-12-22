package es.codeurjc.students.trainfyre.users.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlertSubscriptionTest {

    private static final Set<Long> LINES = Set.of(1L, 2L);
    private static final LocalTime START = LocalTime.of(8, 0);
    private static final LocalTime END = LocalTime.of(10, 0);
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final EnumSet<DayOfWeek> MONDAY = EnumSet.of(DayOfWeek.MONDAY);
    private static final Instant EXPIRATION = Instant.parse("2026-11-03T00:00:00Z");
    private static final String BEFORE = "2026-10-18T00:00:00Z";

    @ParameterizedTest(name = "{0} null")
    @MethodSource("nullFields")
    void shouldRejectNullFields(String field, Set<Long> lines, LocalTime start, LocalTime end, ZoneId zone,
                                EnumSet<DayOfWeek> days, Instant expiration) {
        assertThatThrownBy(() -> new AlertSubscription(lines, start, end, zone, days, expiration))
                .isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> nullFields() {
        return Stream.of(
                Arguments.of("lines", null, START, END, MADRID, MONDAY, EXPIRATION),
                Arguments.of("startTime", LINES, null, END, MADRID, MONDAY, EXPIRATION),
                Arguments.of("endTime", LINES, START, null, MADRID, MONDAY, EXPIRATION),
                Arguments.of("zone", LINES, START, END, null, MONDAY, EXPIRATION),
                Arguments.of("daysOfTheWeek", LINES, START, END, MADRID, null, EXPIRATION),
                Arguments.of("expiration", LINES, START, END, MADRID, MONDAY, null)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidValues")
    void shouldRejectInvalidValues(String scenario, Set<Long> lines, LocalTime start, LocalTime end, ZoneId zone,
                                   EnumSet<DayOfWeek> days) {
        assertThatThrownBy(() -> new AlertSubscription(lines, start, end, zone, days, EXPIRATION))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static Stream<Arguments> invalidValues() {
        return Stream.of(
                Arguments.of("no lines", Set.of(), START, END, MADRID, MONDAY),
                Arguments.of("no days", LINES, START, END, MADRID, EnumSet.noneOf(DayOfWeek.class)),
                Arguments.of("window that ends when it starts", LINES, START, START, MADRID, MONDAY),
                Arguments.of("window that crosses midnight", LINES, LocalTime.of(22, 0), LocalTime.of(2, 0),
                        MADRID, MONDAY),
                Arguments.of("fixed offset instead of a region", LINES, START, END, ZoneOffset.ofHours(2), MONDAY),
                Arguments.of("UTC offset instead of a region", LINES, START, END, ZoneOffset.UTC, MONDAY)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("incidences")
    void shouldBeAffectedOnlyByAnUnfinishedOverlapOnASubscribedLineDayAndWindow(
            String scenario, Set<Long> lineIds, String start, String end, String now, boolean expected) {
        var subscription = new AlertSubscription(LINES, START, END, MADRID, MONDAY, EXPIRATION);

        assertThat(subscription.isAffectedBy(lineIds, Instant.parse(start), Instant.parse(end), Instant.parse(now)))
                .isEqualTo(expected);
    }

    // Monday 19 October 2026 is summer time in Madrid (+02:00): the window is 06:00Z-08:00Z.
    // From Sunday 25 October it is winter time (+01:00): the window is 07:00Z-09:00Z.
    private static Stream<Arguments> incidences() {
        return Stream.of(
                Arguments.of("instant inside the window", Set.of(1L),
                        "2026-10-19T06:30:00Z", "2026-10-19T06:30:00Z", BEFORE, true),
                Arguments.of("one subscribed line is enough", Set.of(3L, 2L),
                        "2026-10-19T06:30:00Z", "2026-10-19T06:30:00Z", BEFORE, true),
                Arguments.of("no subscribed line", Set.of(3L),
                        "2026-10-19T06:30:00Z", "2026-10-19T06:30:00Z", BEFORE, false),
                Arguments.of("ends when the window starts", Set.of(1L),
                        "2026-10-19T05:00:00Z", "2026-10-19T06:00:00Z", BEFORE, true),
                Arguments.of("ends just before the window", Set.of(1L),
                        "2026-10-19T05:00:00Z", "2026-10-19T05:59:59Z", BEFORE, false),
                Arguments.of("starts when the window ends", Set.of(1L),
                        "2026-10-19T08:00:00Z", "2026-10-19T09:00:00Z", BEFORE, true),
                Arguments.of("starts just after the window", Set.of(1L),
                        "2026-10-19T08:00:01Z", "2026-10-19T09:00:00Z", BEFORE, false),
                Arguments.of("inside the window in UTC but not in Madrid", Set.of(1L),
                        "2026-10-19T09:00:00Z", "2026-10-19T09:30:00Z", BEFORE, false),
                Arguments.of("covers the whole window", Set.of(1L),
                        "2026-10-18T20:00:00Z", "2026-10-20T10:00:00Z", BEFORE, true),
                Arguments.of("day not subscribed", Set.of(1L),
                        "2026-10-20T06:30:00Z", "2026-10-20T06:30:00Z", BEFORE, false),
                Arguments.of("07:30 in Madrid after the change to winter time", Set.of(1L),
                        "2026-10-26T06:30:00Z", "2026-10-26T06:30:00Z", BEFORE, false),
                Arguments.of("08:30 in Madrid after the change to winter time", Set.of(1L),
                        "2026-10-26T07:30:00Z", "2026-10-26T07:30:00Z", BEFORE, true),
                Arguments.of("last window before the expiration", Set.of(1L),
                        "2026-11-02T07:30:00Z", "2026-11-02T07:30:00Z", BEFORE, true),
                Arguments.of("first window after the expiration", Set.of(1L),
                        "2026-11-09T07:30:00Z", "2026-11-09T07:30:00Z", BEFORE, false),
                Arguments.of("overlap still going on", Set.of(1L),
                        "2026-10-19T06:00:00Z", "2026-10-19T08:00:00Z", "2026-10-19T07:00:00Z", true),
                Arguments.of("overlap already finished", Set.of(1L),
                        "2026-10-19T06:00:00Z", "2026-10-19T08:00:00Z", "2026-10-19T08:00:01Z", false),
                Arguments.of("overlap finished while the incidence goes on", Set.of(1L),
                        "2026-10-19T06:00:00Z", "2026-10-20T12:00:00Z", "2026-10-20T10:00:00Z", false),
                Arguments.of("overlap finished but a later window is still ahead", Set.of(1L),
                        "2026-10-19T06:00:00Z", "2026-10-26T07:30:00Z", "2026-10-20T10:00:00Z", true)
        );
    }

    @ParameterizedTest(name = "incidence at {0}")
    @CsvSource({"2026-10-19T06:30:00Z, true", "2026-10-19T07:00:00Z, true", "2026-10-19T07:30:00Z, false"})
    void shouldCountOnlyThePartOfTheWindowUpToTheExpiration(String instant, boolean expected) {
        var expiresInsideTheWindow = Instant.parse("2026-10-19T07:00:00Z");
        var subscription = new AlertSubscription(LINES, START, END, MADRID, MONDAY, expiresInsideTheWindow);
        var at = Instant.parse(instant);

        assertThat(subscription.isAffectedBy(Set.of(1L), at, at, Instant.parse(BEFORE))).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0} null")
    @MethodSource("nullIncidenceArguments")
    void shouldRejectNullIncidenceArguments(String argument, Set<Long> lineIds, Instant start, Instant end,
                                            Instant now) {
        var subscription = new AlertSubscription(LINES, START, END, MADRID, MONDAY, EXPIRATION);

        assertThatThrownBy(() -> subscription.isAffectedBy(lineIds, start, end, now))
                .isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> nullIncidenceArguments() {
        var at = Instant.parse("2026-10-19T06:30:00Z");
        return Stream.of(
                Arguments.of("lineIds", null, at, at, at),
                Arguments.of("start", LINES, null, at, at),
                Arguments.of("end", LINES, at, null, at),
                Arguments.of("now", LINES, at, at, null)
        );
    }

    @Test
    void shouldRejectAnIncidenceThatEndsBeforeItStarts() {
        var subscription = new AlertSubscription(LINES, START, END, MADRID, MONDAY, EXPIRATION);
        var start = Instant.parse("2026-10-19T06:30:00Z");
        var end = start.minusSeconds(1);
        var now = Instant.parse(BEFORE);

        assertThatThrownBy(() -> subscription.isAffectedBy(LINES, start, end, now))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldNotChangeWhenTheGivenCollectionsAreModified() {
        var lines = new HashSet<>(LINES);
        var days = EnumSet.of(DayOfWeek.MONDAY);
        var subscription = new AlertSubscription(lines, START, END, MADRID, days, EXPIRATION);

        lines.add(3L);
        days.add(DayOfWeek.TUESDAY);

        assertThat(subscription.lines()).isEqualTo(LINES);
        assertThat(subscription.daysOfTheWeek()).isEqualTo(MONDAY);
    }

    @Test
    void shouldNotChangeWhenTheExposedCollectionsAreModified() {
        var subscription = new AlertSubscription(LINES, START, END, MADRID, MONDAY, EXPIRATION);
        var exposedLines = subscription.lines();

        subscription.daysOfTheWeek().add(DayOfWeek.TUESDAY);

        assertThatThrownBy(() -> exposedLines.add(3L)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(subscription.daysOfTheWeek()).isEqualTo(MONDAY);
    }

    @Test
    void shouldBeEqualWhenItHasTheSameData() {
        var subscription = new AlertSubscription(LINES, START, END, MADRID, MONDAY, EXPIRATION);

        assertThat(subscription).isEqualTo(new AlertSubscription(Set.of(2L, 1L), START, END, MADRID,
                EnumSet.of(DayOfWeek.MONDAY), EXPIRATION));
    }
}
