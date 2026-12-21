package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.UserDetails;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static org.assertj.core.api.Assertions.assertThat;

class UserResponseTest {

    private static final AlertSubscription SUBSCRIPTION = anAlertSubscription().build();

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
