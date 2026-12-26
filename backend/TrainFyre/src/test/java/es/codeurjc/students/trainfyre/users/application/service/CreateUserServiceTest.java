package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import es.codeurjc.students.trainfyre.users.application.port.in.command.CreateUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.EmailAlreadyRegisteredException;
import es.codeurjc.students.trainfyre.users.domain.EmailVerification;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN_HASH;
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

class CreateUserServiceTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final TooManyAttemptsException TOO_MANY = new TooManyAttemptsException(Duration.ofMinutes(5));
    private static final String PASSWORD_HASH = "encoded-password-for-test";
    private static final CreateUserCommand COMMAND = new CreateUserCommand(PABLO, "valid-password", CLIENT);

    private final UserPort userPort = mock(UserPort.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final LinkTokenPort tokenPort = mock(LinkTokenPort.class);
    private final AccountMailPort mailPort = mock(AccountMailPort.class);
    private final AccountAttemptLimits limits = mock(AccountAttemptLimits.class);

    private final CreateUserService service =
            new CreateUserService(userPort, passwordEncoder, tokenPort, mailPort, limits, CLOCK);

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(COMMAND.password())).thenReturn(PASSWORD_HASH);
        when(tokenPort.newToken()).thenReturn(TOKEN);
    }

    @Test
    void shouldSaveAnAccountWaitingForItsAddressWithTheEncodedPasswordAndReturnItsId() {
        UUID result = service.execute(COMMAND);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userPort).save(saved.capture());
        User user = saved.getValue();

        assertThat(user.getId()).isEqualTo(result);
        assertThat(user.getEmail()).isEqualTo(PABLO);
        assertThat(user.getPassword().hash()).isEqualTo(PASSWORD_HASH);
        assertThat(user.getRoles()).isEqualTo(Set.of(Role.USER));
        assertThat(user.getAlertSubscriptions()).isEmpty();
        assertThat(user.getVerification()).isEqualTo(EmailVerification.forNewAccount(PABLO, TOKEN_HASH, NOW));
    }

    @Test
    void shouldEmailTheConfirmationLinkOnceTheAccountIsSaved() {
        service.execute(COMMAND);

        InOrder order = inOrder(userPort, mailPort);
        order.verify(userPort).save(any(User.class));
        order.verify(mailPort).sendEmailConfirmation(PABLO, TOKEN, ConfirmationPurpose.NEW_ACCOUNT);
    }

    @Test
    void shouldRejectAnAddressAnotherAccountHasWithoutSavingOrSending() {
        when(userPort.existsByEmail(PABLO)).thenReturn(true);

        assertThatThrownBy(() -> service.execute(COMMAND)).isInstanceOf(EmailAlreadyRegisteredException.class);

        verify(limits).countEmailRequest(CLIENT);
        verify(limits, never()).countConfirmationTo(any());
        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(mailPort);
    }

    @Test
    void shouldNotTellWhetherTheAddressHasAnAccountToAConnectionThatAsksTooMuch() {
        doThrow(TOO_MANY).when(limits).countEmailRequest(CLIENT);

        assertThatThrownBy(() -> service.execute(COMMAND)).isSameAs(TOO_MANY);

        verifyNoInteractions(userPort, passwordEncoder, mailPort);
    }

    @Test
    void shouldNotRegisterAnAddressThatHasReceivedTooManyLinks() {
        doThrow(TOO_MANY).when(limits).countConfirmationTo(PABLO);

        assertThatThrownBy(() -> service.execute(COMMAND)).isSameAs(TOO_MANY);

        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(mailPort);
    }

    @Test
    void shouldNotSendTheLinkWhenSavingFails() {
        RuntimeException failure = new RuntimeException("Could not save user");
        doThrow(failure).when(userPort).save(any(User.class));

        assertThatThrownBy(() -> service.execute(COMMAND)).isSameAs(failure);

        verifyNoInteractions(mailPort);
    }

    @Test
    void shouldPropagateAnEncodingFailureWithoutSaving() {
        RuntimeException failure = new RuntimeException("Could not encode password");
        when(passwordEncoder.encode(COMMAND.password())).thenThrow(failure);

        assertThatThrownBy(() -> service.execute(COMMAND)).isSameAs(failure);

        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(mailPort);
    }
}
