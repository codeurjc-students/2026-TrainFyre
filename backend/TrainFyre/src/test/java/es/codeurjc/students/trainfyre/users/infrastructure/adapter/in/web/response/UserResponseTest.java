package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.UserDetails;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static org.assertj.core.api.Assertions.assertThat;

class UserResponseTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final AlertSubscription SUBSCRIPTION = anAlertSubscription().build();

    @Test
    void shouldExposeTheEmailItsConfirmationTheRolesAndTheSubscriptionsWithPlainValues() {
        UserResponse response = UserResponse.from(new UserDetails(PABLO, List.of(SUBSCRIPTION), Set.of(Role.USER),
                true, new EmailAddress("new@trainfyre.test")));

        assertThat(response).isEqualTo(new UserResponse("pablo@trainfyre.test",
                List.of(AlertSubscriptionResponse.from(SUBSCRIPTION)), Set.of(Role.USER), true, "new@trainfyre.test"));
    }

    @Test
    void shouldExposeNoPendingEmailWhenNoneWaits() {
        UserResponse response = UserResponse.from(new UserDetails(PABLO, List.of(), Set.of(Role.USER), false, null));

        assertThat(response.emailConfirmed()).isFalse();
        assertThat(response.pendingEmail()).isNull();
        assertThat(response.alertSubscriptions()).isEmpty();
    }
}
