package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserDetailsTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");

    @ParameterizedTest
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnyArgumentIsNull(
            EmailAddress email,
            List<AlertSubscription> alertSubscriptions,
            Set<Role> roles
    ) {
        // When / Then
        assertThrows(
                NullPointerException.class,
                () -> new UserDetails(email, alertSubscriptions, roles, true, null)
        );
    }

    private static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of(null, List.<AlertSubscription>of(),Set.<Role>of()),
                Arguments.of(PABLO, null, Set.<Role>of()),
                Arguments.of(PABLO, List.<AlertSubscription>of(), null)
        );
    }

    @Test
    void shouldKeepSubscriptionsImmutable() {
        var subscription = anAlertSubscription().build();
        var originalSubscriptions = new ArrayList<>(List.of(subscription));
        var details = new UserDetails(PABLO, originalSubscriptions, Set.of(Role.USER), true, null);

        originalSubscriptions.clear();

        assertEquals(List.of(subscription), details.alertSubscriptions());

        assertThrows(
                UnsupportedOperationException.class,
                () -> details.alertSubscriptions().clear()
        );

        assertEquals(List.of(subscription), details.alertSubscriptions());
    }

}
