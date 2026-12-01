package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.UserDetails;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserResponseTest {

    private static final ZonedDateTime START = ZonedDateTime.parse("2026-10-19T08:00:00+02:00[Europe/Madrid]");
    private static final AlertSubscription SUBSCRIPTION = new AlertSubscription(Set.of(1L), START, START.plusHours(2),
            EnumSet.of(DayOfWeek.MONDAY), START.plusMonths(1));

    @Test
    void shouldExposeTheUsernameTheRolesAndTheSubscriptionsWithPlainValues() {
        UserResponse response = UserResponse.from(new UserDetails("pablo", List.of(SUBSCRIPTION), Set.of(Role.USER)));

        assertThat(response).isEqualTo(new UserResponse("pablo",
                List.of(AlertSubscriptionResponse.from(SUBSCRIPTION)), Set.of(Role.USER)));
    }

    @Test
    void shouldExposeNoSubscriptionsWhenTheUserHasNone() {
        UserResponse response = UserResponse.from(new UserDetails("pablo", List.of(), Set.of(Role.USER)));

        assertThat(response.alertSubscriptions()).isEmpty();
    }
}
