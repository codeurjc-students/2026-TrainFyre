package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static org.assertj.core.api.Assertions.assertThat;

class AlertSubscriptionResponseTest {

    @Test
    void shouldExposeTheSubscriptionDataWithPlainValues() {
        var subscription = anAlertSubscription().withLines(1L, 10L)
                .withDays(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY).build();

        AlertSubscriptionResponse response = AlertSubscriptionResponse.from(subscription);

        assertThat(response).isEqualTo(new AlertSubscriptionResponse(Set.of(1L, 10L), LocalTime.of(8, 0),
                LocalTime.of(10, 0), ZoneId.of("Europe/Madrid"), Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                Instant.parse("2026-12-31T23:59:59Z")));
    }
}
