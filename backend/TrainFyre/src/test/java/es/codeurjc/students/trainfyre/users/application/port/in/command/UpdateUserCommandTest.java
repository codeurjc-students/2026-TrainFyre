package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CURRENT_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UpdateUserCommandTest {

    private static final EmailAddress NEW_EMAIL = new EmailAddress("new@trainfyre.test");

    private static final UUID USER_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    private static final AuthenticatedUser REQUESTER =
            new AuthenticatedUser(USER_ID, Set.of(Role.USER));

    @Test
    void shouldThrowNullPointerExceptionWhenIdIsNull() {
        assertThrows(
                NullPointerException.class,
                () -> new UpdateUserCommand(
                        REQUESTER,
                        null,
                        NEW_EMAIL,
                        null,
                        CURRENT_PASSWORD,
                        List.of(),
                        List.of(), CLIENT
                )
        );
    }

    @ParameterizedTest(name = "[{index}] add={0}, remove={1}")
    @MethodSource("listsWithoutChanges")
    void shouldThrowNullPointerExceptionWhenNoChangesAreProvided(
            List<AlertSubscription> subscriptionsToAdd,
            List<AlertSubscription> subscriptionsToDelete
    ) {
        assertThrows(
                NullPointerException.class,
                () -> new UpdateUserCommand(
                        REQUESTER,
                        USER_ID,
                        null,
                        null,
                        null,
                        subscriptionsToAdd,
                        subscriptionsToDelete, CLIENT
                )
        );
    }

    @ParameterizedTest(name = "[{index}] add={0}, remove={1}")
    @MethodSource("listsWithoutChanges")
    void shouldAcceptUsernameUpdateEvenWhenListsProvideNoChanges(
            List<AlertSubscription> subscriptionsToAdd,
            List<AlertSubscription> subscriptionsToDelete
    ) {
        assertDoesNotThrow(
                () -> new UpdateUserCommand(
                        REQUESTER,
                        USER_ID,
                        NEW_EMAIL,
                        null,
                        CURRENT_PASSWORD,
                        subscriptionsToAdd,
                        subscriptionsToDelete, CLIENT
                )
        );
    }

    @ParameterizedTest(name = "[{index}] add={0}, remove={1}")
    @MethodSource("listsWithoutChanges")
    void shouldAcceptPasswordUpdateEvenWhenListsProvideNoChanges(
            List<AlertSubscription> subscriptionsToAdd,
            List<AlertSubscription> subscriptionsToDelete
    ) {
        assertDoesNotThrow(
                () -> new UpdateUserCommand(
                        REQUESTER,
                        USER_ID,
                        null,
                        "new-password",
                        CURRENT_PASSWORD,
                        subscriptionsToAdd,
                        subscriptionsToDelete, CLIENT
                )
        );
    }

    @Test
    void shouldNeedTheCurrentPasswordToChangeTheEmailOrThePasswordButNotTheAlerts() {
        List<AlertSubscription> alerts = List.of(anAlertSubscription().build());

        assertThrows(NullPointerException.class, () -> new UpdateUserCommand(REQUESTER, USER_ID, NEW_EMAIL, null, null, null, null, CLIENT));
        assertThrows(NullPointerException.class,
                () -> new UpdateUserCommand(REQUESTER, USER_ID, null, "new-password", null, null, null, CLIENT));
        assertDoesNotThrow(() -> new UpdateUserCommand(REQUESTER, USER_ID, null, null, null, alerts, alerts, CLIENT));
    }

    @Test
    void shouldHideBothPasswordsWhenPrinted() {
        assertThat(new UpdateUserCommand(REQUESTER, USER_ID, null, "new-password", CURRENT_PASSWORD, null, null, CLIENT).toString())
                .contains("password=****", "currentPassword=****").doesNotContain("new-password", CURRENT_PASSWORD);
    }

    private static Stream<Arguments> listsWithoutChanges() {
        List<AlertSubscription> empty = List.of();

        return Stream.of(
                Arguments.of(null, null),
                Arguments.of(empty, null),
                Arguments.of(null, empty),
                Arguments.of(empty, empty)
        );
    }
}
