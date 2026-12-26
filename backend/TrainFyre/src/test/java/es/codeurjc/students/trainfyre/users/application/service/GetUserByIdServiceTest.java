package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.users.application.port.in.query.GetUserByIdQuery;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.UserDetails;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN_HASH;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GetUserByIdServiceTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");

    private static final UUID USER_ID =
            UUID.fromString("73a06591-345c-4eae-9f49-dfeef592a148");

    private static final AuthenticatedUser REQUESTER =
            new AuthenticatedUser(USER_ID, Set.of(Role.USER));

    private final UserPort userPort = mock(UserPort.class);
    private final GetUserByIdService service = new GetUserByIdService(userPort, CLOCK);

    @Test
    void shouldReturnUserDetailsWhenUserExists() {
        // Given
        GetUserByIdQuery query = new GetUserByIdQuery(REQUESTER, USER_ID);

        AlertSubscription subscription = anAlertSubscription().withLines(1L, 2L).withDays(DayOfWeek.MONDAY, DayOfWeek.THURSDAY).build();

        List<AlertSubscription> subscriptions = List.of(subscription);

        User user = User.reconstitute(
                USER_ID,
                0L,
                PABLO,
                passwordOf("stored-password"),
                Set.of(Role.USER),
                subscriptions,
                CONFIRMED
        );

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        // When
        UserDetails result = service.execute(query);

        // Then
        assertNotNull(result);
        assertAll(
                () -> assertEquals(PABLO, result.email()),
                () -> assertEquals(subscriptions, result.alertSubscriptions())
        );
    }

    @Test
    void shouldReturnEmptySubscriptionsWhenUserHasNoSubscriptions() {
        // Given
        GetUserByIdQuery query = new GetUserByIdQuery(REQUESTER, USER_ID);

        User user = User.reconstitute(
                USER_ID,
                0L,
                PABLO,
                passwordOf("stored-password"),
                Set.of(Role.USER),
                List.of(),
                CONFIRMED
        );

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        // When
        UserDetails result = service.execute(query);

        // Then
        assertNotNull(result);
        assertAll(
                () -> assertEquals(PABLO, result.email()),
                () -> assertEquals(List.of(), result.alertSubscriptions())
        );
    }

    @Test
    void shouldPropagateExceptionWhenFindingUserFails() {
        // Given
        GetUserByIdQuery query = new GetUserByIdQuery(REQUESTER, USER_ID);

        RuntimeException persistenceFailure =
                new RuntimeException("Could not find user");

        when(userPort.findById(USER_ID, User.class))
                .thenThrow(persistenceFailure);

        // When
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.execute(query)
        );

        // Then
        assertSame(persistenceFailure, thrown);
    }

    @Test
    void shouldTellAConfirmedAccountAndTheNewAddressItWaitsFor() {
        var newEmail = new EmailAddress("new@trainfyre.test");
        User user = User.reconstitute(USER_ID, 0L, PABLO, passwordOf("stored-password"), Set.of(Role.USER), List.of(), CONFIRMED);
        user.requestEmailChange(newEmail, TOKEN_HASH, NOW);
        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        UserDetails result = service.execute(new GetUserByIdQuery(REQUESTER, USER_ID));

        assertAll(
                () -> assertTrue(result.emailConfirmed()),
                () -> assertEquals(newEmail, result.pendingEmail())
        );
    }

    @Test
    void shouldTellANewAccountIsNotConfirmedWithoutAnyNewAddress() {
        User user = User.register(PABLO, "stored-password", TOKEN_HASH, NOW);
        when(userPort.findById(user.getId(), User.class)).thenReturn(user);
        var owner = new AuthenticatedUser(user.getId(), Set.of(Role.USER));

        UserDetails result = service.execute(new GetUserByIdQuery(owner, user.getId()));

        assertAll(
                () -> assertFalse(result.emailConfirmed()),
                () -> assertNull(result.pendingEmail())
        );
    }

    @Test
    void shouldForgetAChangeThatHasExpired() {
        User user = User.reconstitute(USER_ID, 0L, PABLO, passwordOf("stored-password"), Set.of(Role.USER), List.of(), CONFIRMED);
        user.requestEmailChange(new EmailAddress("new@trainfyre.test"), TOKEN_HASH, NOW.minus(Duration.ofHours(24)));
        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        assertNull(service.execute(new GetUserByIdQuery(REQUESTER, USER_ID)).pendingEmail());
    }

}
