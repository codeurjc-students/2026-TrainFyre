package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import es.codeurjc.students.trainfyre.users.application.port.in.command.UpdateUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.EmailAlreadyRegisteredException;
import es.codeurjc.students.trainfyre.users.domain.EmailVerification;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.WrongCurrentPasswordException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CURRENT_PASSWORD;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN_HASH;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UpdateUserServiceTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final EmailAddress NEW_EMAIL = new EmailAddress("new@trainfyre.test");

    private static final UUID USER_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    private static final AuthenticatedUser REQUESTER =
            new AuthenticatedUser(USER_ID, Set.of(Role.USER));

    private static final String ORIGINAL_PASSWORD_HASH = "original-hash-for-test";
    private static final String NEW_PASSWORD_HASH = "new-hash-for-test";
    private static final String NEW_RAW_PASSWORD = "new-password";

    private final UserPort userPort = mock(UserPort.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final LinkTokenPort tokenPort = mock(LinkTokenPort.class);
    private final AccountMailPort mailPort = mock(AccountMailPort.class);
    private final AccountAttemptLimits limits = mock(AccountAttemptLimits.class);

    private final UpdateUserService service =
            new UpdateUserService(userPort, passwordEncoder, new CurrentPasswordCheck(passwordEncoder, limits), tokenPort, mailPort, limits, CLOCK);

    @BeforeEach
    void setUp() {
        when(tokenPort.newToken()).thenReturn(TOKEN);
        when(passwordEncoder.matches(CURRENT_PASSWORD, ORIGINAL_PASSWORD_HASH)).thenReturn(true);
    }

    @ParameterizedTest(name = "[{index}] email={0}")
    @MethodSource("credentialUpdates")
    void shouldUpdateProvidedCredentialsAndPreserveOtherFields(
            EmailAddress email,
            String password,
            EmailAddress expectedEmail,
            String expectedPasswordHash
    ) {
        // Given
        AlertSubscription existingSubscription = subscription(1L);
        User user = existingUser(existingSubscription);

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        if (password != null) {
            when(passwordEncoder.encode(password))
                    .thenReturn(NEW_PASSWORD_HASH);
        }

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID, email, password, CURRENT_PASSWORD, null, null, CLIENT
        );

        // When
        Void result = service.execute(command);

        // Then
        assertNull(result);
        assertSavedUser(
                expectedEmail,
                expectedPasswordHash,
                List.of(existingSubscription)
        );

        if (password == null) {
            verify(passwordEncoder, never()).encode(any());
        }
    }

    @Test
    void shouldPreserveSubscriptionsWhenBothListsAreEmpty() {
        // Given
        AlertSubscription existingSubscription = subscription(1L);
        User user = existingUser(existingSubscription);

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID, NEW_EMAIL, null, CURRENT_PASSWORD, List.of(), List.of(), CLIENT
        );

        // When
        service.execute(command);

        // Then: a confirmed account keeps its address until the new one is confirmed
        assertSavedUser(
                PABLO,
                ORIGINAL_PASSWORD_HASH,
                List.of(existingSubscription)
        );
    }

    @Test
    void shouldAddSubscriptionsAndPreserveExistingOnes() {
        // Given
        AlertSubscription existingSubscription = subscription(1L);
        AlertSubscription firstToAdd = subscription(2L);
        AlertSubscription secondToAdd = subscription(3L);
        User user = existingUser(existingSubscription);

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID,
                null,
                null,
                null,
                List.of(firstToAdd, secondToAdd),
                null, CLIENT
        );

        // When
        service.execute(command);

        // Then
        assertSavedUser(
                PABLO,
                ORIGINAL_PASSWORD_HASH,
                List.of(existingSubscription, firstToAdd, secondToAdd)
        );
    }

    @Test
    void shouldDeleteSubscriptionsAndPreserveRemainingOnes() {
        // Given
        AlertSubscription firstToDelete = subscription(1L);
        AlertSubscription secondToDelete = subscription(2L);
        AlertSubscription remainingSubscription = subscription(3L);
        User user = existingUser(
                firstToDelete,
                secondToDelete,
                remainingSubscription
        );

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID,
                null,
                null,
                null,
                null,
                List.of(firstToDelete, secondToDelete), CLIENT
        );

        // When
        service.execute(command);

        // Then
        assertSavedUser(
                PABLO,
                ORIGINAL_PASSWORD_HASH,
                List.of(remainingSubscription)
        );
    }

    @Test
    void shouldReplaceAnAlertOfAnAccountThatHasTheMaximum() {
        AlertSubscription[] existing = LongStream.rangeClosed(1, User.MAX_ALERT_SUBSCRIPTIONS)
                .mapToObj(UpdateUserServiceTest::subscription).toArray(AlertSubscription[]::new);
        AlertSubscription replacement = subscription(User.MAX_ALERT_SUBSCRIPTIONS + 1L);
        User user = existingUser(existing);
        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        service.execute(new UpdateUserCommand(REQUESTER, USER_ID, null, null, null, List.of(replacement), List.of(existing[0]), CLIENT));

        verify(userPort).save(user);
        assertThat(user.getAlertSubscriptions()).hasSameSizeAs(existing).contains(replacement).doesNotContain(existing[0]);
    }

    @Test
    void shouldUpdateCredentialsAndSubscriptionsTogether() {
        // Given
        AlertSubscription toDelete = subscription(1L);
        AlertSubscription toKeep = subscription(2L);
        AlertSubscription toAdd = subscription(3L);
        User user = existingUser(toDelete, toKeep);

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);
        when(passwordEncoder.encode(NEW_RAW_PASSWORD))
                .thenReturn(NEW_PASSWORD_HASH);

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID,
                NEW_EMAIL,
                NEW_RAW_PASSWORD,
                CURRENT_PASSWORD,
                List.of(toAdd),
                List.of(toDelete), CLIENT
        );

        // When
        service.execute(command);

        // Then
        assertSavedUser(
                PABLO,
                NEW_PASSWORD_HASH,
                List.of(toKeep, toAdd)
        );
    }

    @Test
    void shouldRejectDuplicateSubscriptionWithoutSaving() {
        // Given
        User user = existingUser(subscription(1L));

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID,
                null,
                null,
                null,
                List.of(subscription(1L)),
                null, CLIENT
        );

        // When
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(command)
        );

        // Then
        verify(userPort, never()).save(any(User.class));
    }

    @Test
    void shouldRejectDeletingSubscriptionNotOwnedByUserWithoutSaving() {
        // Given
        User user = existingUser(subscription(1L));

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID,
                null,
                null,
                null,
                null,
                List.of(subscription(2L)), CLIENT
        );

        // When
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(command)
        );

        // Then
        verify(userPort, never()).save(any(User.class));
    }

    @Test
    void shouldPropagateExceptionWhenFindingUserFailsWithoutSaving() {
        // Given
        RuntimeException retrievalFailure =
                new RuntimeException("Could not find user");

        when(userPort.findById(USER_ID, User.class))
                .thenThrow(retrievalFailure);

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID, NEW_EMAIL, null, CURRENT_PASSWORD, null, null, CLIENT
        );

        // When
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.execute(command)
        );

        // Then
        assertSame(retrievalFailure, thrown);
        verify(userPort, never()).save(any(User.class));
    }

    @Test
    void shouldPropagateExceptionWhenSavingFails() {
        // Given
        User user = existingUser();

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        RuntimeException persistenceFailure =
                new RuntimeException("Could not save user");

        doThrow(persistenceFailure)
                .when(userPort)
                .save(any(User.class));

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID, NEW_EMAIL, null, CURRENT_PASSWORD, null, null, CLIENT
        );

        // When
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.execute(command)
        );

        // Then
        assertSame(persistenceFailure, thrown);
    }

    @Test
    void shouldPropagateEncodingFailureWithoutChangingPasswordOrSaving() {
        // Given
        User user = existingUser();

        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        RuntimeException encodingFailure =
                new RuntimeException("Could not encode password");

        when(passwordEncoder.encode(NEW_RAW_PASSWORD))
                .thenThrow(encodingFailure);

        UpdateUserCommand command = new UpdateUserCommand(
                REQUESTER, USER_ID, null, NEW_RAW_PASSWORD, CURRENT_PASSWORD, null, null, CLIENT
        );

        // When
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.execute(command)
        );

        // Then
        assertAll(
                () -> assertSame(encodingFailure, thrown),
                () -> assertEquals(
                        ORIGINAL_PASSWORD_HASH,
                        user.getPassword().hash()
                )
        );
        verify(userPort, never()).save(any(User.class));
    }

    private void assertSavedUser(
            EmailAddress expectedEmail,
            String expectedPasswordHash,
            List<AlertSubscription> expectedSubscriptions
    ) {
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userPort).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        List<AlertSubscription> savedSubscriptions =
                savedUser.getAlertSubscriptions();

        assertAll(
                () -> assertEquals(USER_ID, savedUser.getId()),
                () -> assertEquals(expectedEmail, savedUser.getEmail()),
                () -> assertEquals(
                        expectedPasswordHash,
                        savedUser.getPassword().hash()
                ),
                () -> assertEquals(
                        expectedSubscriptions.size(),
                        savedSubscriptions.size()
                ),
                () -> assertTrue(
                        savedSubscriptions.containsAll(expectedSubscriptions)
                )
        );
    }

    private static User existingUser(AlertSubscription... subscriptions) {
        return User.reconstitute(
                USER_ID,
                0L,
                PABLO,
                passwordOf(ORIGINAL_PASSWORD_HASH),
                Set.of(Role.USER),
                new ArrayList<>(List.of(subscriptions)),
                CONFIRMED
        );
    }

    private static AlertSubscription subscription(long lineId) {
        return anAlertSubscription().withLines(lineId).build();
    }

    private static Stream<Arguments> credentialUpdates() {
        return Stream.of(
                Arguments.of(
                        NEW_EMAIL,
                        null,
                        PABLO,
                        ORIGINAL_PASSWORD_HASH
                ),
                Arguments.of(
                        null,
                        NEW_RAW_PASSWORD,
                        PABLO,
                        NEW_PASSWORD_HASH
                ),
                Arguments.of(
                        NEW_EMAIL,
                        NEW_RAW_PASSWORD,
                        PABLO,
                        NEW_PASSWORD_HASH
                )
        );
    }

    @Test
    void shouldWaitForTheNewAddressOfAConfirmedAccountAndEmailItTheLink() {
        when(userPort.findById(USER_ID, User.class)).thenReturn(existingUser());

        service.execute(new UpdateUserCommand(REQUESTER, USER_ID, NEW_EMAIL, null, CURRENT_PASSWORD, null, null, CLIENT));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userPort).save(saved.capture());
        assertEquals(PABLO, saved.getValue().getEmail());
        assertEquals(Optional.of(NEW_EMAIL), saved.getValue().getVerification().pendingChange(NOW));

        InOrder order = inOrder(userPort, mailPort);
        order.verify(userPort).save(any(User.class));
        order.verify(mailPort).sendEmailConfirmation(NEW_EMAIL, TOKEN, ConfirmationPurpose.EMAIL_CHANGE);
    }

    @Test
    void shouldGiveAnAccountNotConfirmedTheNewAddressAndEmailItTheLinkOfANewAccount() {
        User unconfirmed = User.reconstitute(USER_ID, 0L, PABLO, passwordOf(ORIGINAL_PASSWORD_HASH), Set.of(Role.USER),
                new ArrayList<>(), EmailVerification.forNewAccount(PABLO, "old-token-hash", NOW.minusSeconds(60)));
        when(userPort.findById(USER_ID, User.class)).thenReturn(unconfirmed);

        service.execute(new UpdateUserCommand(REQUESTER, USER_ID, NEW_EMAIL, null, CURRENT_PASSWORD, null, null, CLIENT));

        assertEquals(NEW_EMAIL, unconfirmed.getEmail());
        assertEquals(TOKEN_HASH, unconfirmed.getVerification().pending().token().hash());
        verify(mailPort).sendEmailConfirmation(NEW_EMAIL, TOKEN, ConfirmationPurpose.NEW_ACCOUNT);
    }

    @Test
    void shouldRejectAnAddressAnotherAccountHasWithoutSavingOrSending() {
        when(userPort.findById(USER_ID, User.class)).thenReturn(existingUser());
        when(userPort.existsByEmail(NEW_EMAIL)).thenReturn(true);
        UpdateUserCommand command = new UpdateUserCommand(REQUESTER, USER_ID, NEW_EMAIL, null, CURRENT_PASSWORD, null, null, CLIENT);

        assertThrows(EmailAlreadyRegisteredException.class, () -> service.execute(command));

        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(mailPort);
    }

    @ParameterizedTest(name = "[{index}] email={0}, password={1}")
    @MethodSource("credentialUpdates")
    void shouldRejectChangingTheEmailOrThePasswordWithAnotherCurrentPassword(EmailAddress email, String password) {
        when(userPort.findById(USER_ID, User.class)).thenReturn(existingUser());
        UpdateUserCommand command = new UpdateUserCommand(REQUESTER, USER_ID, email, password, "another-password", null, null, CLIENT);

        assertThrows(WrongCurrentPasswordException.class, () -> service.execute(command));

        verify(limits).countWrongPassword(USER_ID);
        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(tokenPort, mailPort);
    }

    @Test
    void shouldNotCheckTheCurrentPasswordAfterTooManyWrongOnes() {
        TooManyAttemptsException tooMany = new TooManyAttemptsException(Duration.ofMinutes(5));
        when(userPort.findById(USER_ID, User.class)).thenReturn(existingUser());
        doThrow(tooMany).when(limits).assertCanCheckPassword(USER_ID);
        UpdateUserCommand command = new UpdateUserCommand(REQUESTER, USER_ID, NEW_EMAIL, null, CURRENT_PASSWORD, null, null, CLIENT);

        assertSame(tooMany, assertThrows(TooManyAttemptsException.class, () -> service.execute(command)));

        verifyNoInteractions(passwordEncoder, tokenPort, mailPort);
    }

    @ParameterizedTest
    @MethodSource("exceededEmailLimits")
    void shouldNotChangeTheAddressWhenTooManyLinksWereAsked(Consumer<AccountAttemptLimits> exceeded) {
        TooManyAttemptsException tooMany = new TooManyAttemptsException(Duration.ofMinutes(5));
        when(userPort.findById(USER_ID, User.class)).thenReturn(existingUser());
        exceeded.accept(doThrow(tooMany).when(limits));
        UpdateUserCommand command = new UpdateUserCommand(REQUESTER, USER_ID, NEW_EMAIL, null, CURRENT_PASSWORD, null, null, CLIENT);

        assertSame(tooMany, assertThrows(TooManyAttemptsException.class, () -> service.execute(command)));

        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(mailPort);
    }

    private static Stream<Consumer<AccountAttemptLimits>> exceededEmailLimits() {
        return Stream.of(limits -> limits.countEmailRequest(CLIENT), limits -> limits.countConfirmationTo(NEW_EMAIL));
    }

    @Test
    void shouldChangeTheAlertsWithoutThePassword() {
        when(userPort.findById(USER_ID, User.class)).thenReturn(existingUser());

        service.execute(new UpdateUserCommand(REQUESTER, USER_ID, null, null, null, List.of(subscription(1L)), null, CLIENT));

        assertSavedUser(PABLO, ORIGINAL_PASSWORD_HASH, List.of(subscription(1L)));
        verifyNoInteractions(passwordEncoder, limits);
    }

    /** A new password forgets the address that waited, but not the one that comes with it. */
    @Test
    void shouldWaitForTheAddressThatIsAskedTogetherWithANewPassword() {
        User user = existingUser();
        when(userPort.findById(USER_ID, User.class)).thenReturn(user);
        when(passwordEncoder.encode(NEW_RAW_PASSWORD)).thenReturn(NEW_PASSWORD_HASH);

        service.execute(new UpdateUserCommand(REQUESTER, USER_ID, NEW_EMAIL, NEW_RAW_PASSWORD, CURRENT_PASSWORD, null, null, CLIENT));

        assertEquals(NEW_PASSWORD_HASH, user.getPassword().hash());
        assertEquals(Optional.of(NEW_EMAIL), user.getVerification().pendingChange(NOW));
        verify(mailPort).sendEmailConfirmation(NEW_EMAIL, TOKEN, ConfirmationPurpose.EMAIL_CHANGE);
    }

    @Test
    void shouldNotSendAnyLinkWhenTheAddressDoesNotChange() {
        when(userPort.findById(USER_ID, User.class)).thenReturn(existingUser());
        when(passwordEncoder.encode(NEW_RAW_PASSWORD)).thenReturn(NEW_PASSWORD_HASH);

        service.execute(new UpdateUserCommand(REQUESTER, USER_ID, null, NEW_RAW_PASSWORD, CURRENT_PASSWORD, null, null, CLIENT));

        verifyNoInteractions(tokenPort, mailPort);
    }

}
