package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AlertSubscriptionResponseTest {

    private static final ZonedDateTime START = ZonedDateTime.parse("2026-10-19T08:00:00+02:00[Europe/Madrid]");

    @Test
    void shouldExposeTheSubscriptionDataWithPlainValues() {
        AlertSubscription subscription = new AlertSubscription(Set.of(1L, 10L), START, START.plusHours(2),
                EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), START.plusMonths(1));

        AlertSubscriptionResponse response = AlertSubscriptionResponse.from(subscription);

        assertThat(response).isEqualTo(new AlertSubscriptionResponse(Set.of(1L, 10L), START, START.plusHours(2),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), START.plusMonths(1)));
    }
}
