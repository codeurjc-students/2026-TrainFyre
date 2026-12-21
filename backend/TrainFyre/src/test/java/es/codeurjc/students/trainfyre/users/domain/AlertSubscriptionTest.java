package es.codeurjc.students.trainfyre.users.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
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
