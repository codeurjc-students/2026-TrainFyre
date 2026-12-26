package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResendEmailConfirmationCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.InvalidEmailConfirmationException;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.UserAccessDeniedException;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN_HASH;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ResendEmailConfirmationServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final AuthenticatedUser REQUESTER = new AuthenticatedUser(USER_ID, Set.of(Role.USER));
    private static final ResendEmailConfirmationCommand COMMAND = new ResendEmailConfirmationCommand(REQUESTER, USER_ID, CLIENT);
    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final EmailAddress NEW_EMAIL = new EmailAddress("new@trainfyre.test");
    private static final String OLD_TOKEN_HASH = LinkToken.hashOf("old-token");

    private final UserPort userPort = mock(UserPort.class);
    private final LinkTokenPort tokenPort = mock(LinkTokenPort.class);
    private final AccountMailPort mailPort = mock(AccountMailPort.class);
    private final AccountAttemptLimits limits = mock(AccountAttemptLimits.class);
    private final ResendEmailConfirmationService service =
            new ResendEmailConfirmationService(userPort, tokenPort, mailPort, limits, CLOCK);

    @BeforeEach
    void setUp() {
        when(tokenPort.newToken()).thenReturn(TOKEN);
    }

    @Test
    void shouldSendANewAccountANewLinkAndForgetTheOldOne() {
        User user = User.register(PABLO, "password-hash", OLD_TOKEN_HASH, NOW.minusSeconds(60));
        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        service.execute(COMMAND);

        assertThat(user.getVerification().pending().token().hash()).isEqualTo(TOKEN_HASH);
        InOrder order = inOrder(userPort, mailPort);
        order.verify(userPort).save(user);
        order.verify(mailPort).sendEmailConfirmation(PABLO, TOKEN, ConfirmationPurpose.NEW_ACCOUNT);
    }

    @Test
    void shouldSendTheNewAddressOfAConfirmedAccountItsLinkAgain() {
        User user = User.reconstitute(USER_ID, 0L, PABLO, passwordOf("password-hash"), Set.of(Role.USER), List.of(), CONFIRMED);
        user.requestEmailChange(NEW_EMAIL, OLD_TOKEN_HASH, NOW.minusSeconds(60));
        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        service.execute(COMMAND);

        verify(mailPort).sendEmailConfirmation(NEW_EMAIL, TOKEN, ConfirmationPurpose.EMAIL_CHANGE);
    }

    @Test
    void shouldRejectAnAccountWithNothingWaitingWithoutSavingOrSending() {
        User user = User.reconstitute(USER_ID, 0L, PABLO, passwordOf("password-hash"), Set.of(Role.USER), List.of(), CONFIRMED);
        when(userPort.findById(USER_ID, User.class)).thenReturn(user);

        assertThatThrownBy(() -> service.execute(COMMAND)).isInstanceOf(InvalidEmailConfirmationException.class);

        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(mailPort);
    }

    @ParameterizedTest
    @MethodSource("exceededLimits")
    void shouldKeepTheLastLinkWhenItIsAskedTooManyTimes(Consumer<AccountAttemptLimits> exceeded) {
        TooManyAttemptsException tooMany = new TooManyAttemptsException(Duration.ofMinutes(5));
        when(userPort.findById(USER_ID, User.class)).thenReturn(User.register(PABLO, "password-hash", OLD_TOKEN_HASH, NOW));
        exceeded.accept(doThrow(tooMany).when(limits));

        assertThatThrownBy(() -> service.execute(COMMAND)).isSameAs(tooMany);

        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(mailPort);
    }

    private static Stream<Consumer<AccountAttemptLimits>> exceededLimits() {
        return Stream.of(limits -> limits.countEmailRequest(CLIENT), limits -> limits.countConfirmationTo(PABLO));
    }

    @Test
    void shouldRejectAnotherUserWithoutLookingTheAccountUp() {
        var another = new AuthenticatedUser(UUID.randomUUID(), Set.of(Role.USER));

        assertThatThrownBy(() -> service.execute(new ResendEmailConfirmationCommand(another, USER_ID, CLIENT)))
                .isInstanceOf(UserAccessDeniedException.class);

        verifyNoInteractions(userPort, mailPort);
    }
}
