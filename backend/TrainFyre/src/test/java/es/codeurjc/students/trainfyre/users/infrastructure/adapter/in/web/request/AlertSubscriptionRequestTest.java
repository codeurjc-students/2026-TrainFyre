package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;

class AlertSubscriptionRequestTest {

    private static final ZonedDateTime START = ZonedDateTime.parse("2026-10-19T08:00:00+02:00[Europe/Madrid]");
    private static final ZonedDateTime END = START.plusHours(2);
    private static final ZonedDateTime EXPIRATION = START.plusMonths(1);
    private static final Set<Long> LINES = Set.of(1L, 10L);
    private static final Set<DayOfWeek> DAYS = Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);

    private static AlertSubscriptionRequest valid() {
        return new AlertSubscriptionRequest(LINES, START, END, DAYS, EXPIRATION);
    }

    @Test
    void shouldAcceptRequestWithAllTheData() {
        assertThat(violatedPaths(valid())).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("requestsWithInvalidData")
    void shouldRejectMissingOrEmptyData(String scenario, AlertSubscriptionRequest request, String expectedPath) {
        assertThat(violatedPaths(request)).contains(expectedPath);
    }

    @Test
    void shouldBuildTheSubscriptionWithTheSameData() {
        AlertSubscription subscription = valid().toDomain();

        assertThat(subscription).isEqualTo(new AlertSubscription(LINES, START, END,
                EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), EXPIRATION));
    }

    private static Stream<Arguments> requestsWithInvalidData() {
        Set<Long> linesWithNull = new HashSet<>();
        linesWithNull.add(null);
        Set<DayOfWeek> daysWithNull = new HashSet<>();
        daysWithNull.add(null);

        return Stream.of(
                Arguments.of("null lines", new AlertSubscriptionRequest(null, START, END, DAYS, EXPIRATION), "lines"),
                Arguments.of("empty lines", new AlertSubscriptionRequest(Set.of(), START, END, DAYS, EXPIRATION),
                        "lines"),
                Arguments.of("null line", new AlertSubscriptionRequest(linesWithNull, START, END, DAYS, EXPIRATION),
                        "lines[].<iterable element>"),
                Arguments.of("null start", new AlertSubscriptionRequest(LINES, null, END, DAYS, EXPIRATION),
                        "startTime"),
                Arguments.of("null end", new AlertSubscriptionRequest(LINES, START, null, DAYS, EXPIRATION), "endTime"),
                Arguments.of("null days", new AlertSubscriptionRequest(LINES, START, END, null, EXPIRATION),
                        "daysOfTheWeek"),
                Arguments.of("empty days", new AlertSubscriptionRequest(LINES, START, END, Set.of(), EXPIRATION),
                        "daysOfTheWeek"),
                Arguments.of("null day", new AlertSubscriptionRequest(LINES, START, END, daysWithNull, EXPIRATION),
                        "daysOfTheWeek[].<iterable element>"),
                Arguments.of("null expiration", new AlertSubscriptionRequest(LINES, START, END, DAYS, null),
                        "expiration")
        );
    }
}
