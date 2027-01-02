package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AccessToken;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import es.codeurjc.students.trainfyre.users.application.port.in.command.LoginCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.InvalidCredentialsException;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    private static final EmailAddress ALICE = new EmailAddress("alice@trainfyre.test");
    private static final EmailAddress GHOST = new EmailAddress("ghost@trainfyre.test");

    private static final String DUMMY_HASH = "dummy-hash";

    @Mock
    private UserPort userPort;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AccessTokenIssuer accessTokenIssuer;

    @Mock
    private AccountAttemptLimits limits;

    private LoginService service;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(any())).thenReturn(DUMMY_HASH);
        service = new LoginService(userPort, passwordEncoder, accessTokenIssuer, limits, CLOCK);
    }

    @Test
    void issuesTokenForValidCredentials() {
        UUID id = UUID.randomUUID();
        User user = User.reconstitute(id, 0L, ALICE, passwordOf("stored-hash"), Set.of(Role.USER), List.of(), CONFIRMED);
        AccessToken token = new AccessToken("jwt", Duration.ofMinutes(15));

        when(userPort.findByEmail(ALICE)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct-password", "stored-hash")).thenReturn(true);
        when(accessTokenIssuer.issue(new AuthenticatedUser(id, Set.of(Role.USER)), NOW)).thenReturn(token);

        assertThat(service.execute(new LoginCommand(ALICE, "correct-password", CLIENT))).isEqualTo(token);
        verify(limits, never()).countFailedSignIn(any(), any());
        verify(limits).countSignIn(ALICE, CLIENT);
    }

    @ParameterizedTest
    @MethodSource("exceededLimits")
    void rejectsWithoutCheckingThePasswordWhenThereAreTooManyAttempts(Consumer<AccountAttemptLimits> exceeded) {
        TooManyAttemptsException tooMany = new TooManyAttemptsException(Duration.ofMinutes(5));
        exceeded.accept(doThrow(tooMany).when(limits));

        assertThatThrownBy(() -> service.execute(new LoginCommand(ALICE, "correct-password", CLIENT))).isSameAs(tooMany);

        verify(passwordEncoder, never()).matches(any(), any());
        verifyNoInteractions(userPort, accessTokenIssuer);
    }

    private static Stream<Consumer<AccountAttemptLimits>> exceededLimits() {
        return Stream.of(limits -> limits.assertCanSignIn(ALICE, CLIENT), limits -> limits.countSignIn(ALICE, CLIENT));
    }

    @Test
    void rejectsWrongPassword() {
        User user = User.reconstitute(UUID.randomUUID(), 0L, ALICE, passwordOf("stored-hash"), Set.of(Role.USER), List.of(), CONFIRMED);

        when(userPort.findByEmail(ALICE)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        assertThatThrownBy(() -> service.execute(new LoginCommand(ALICE, "wrong-password", CLIENT)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(limits).countFailedSignIn(ALICE, CLIENT);
        verifyNoInteractions(accessTokenIssuer);
    }

    @Test
    void rejectsUnknownUserAfterHashingAgainstDummyHash() {
        when(userPort.findByEmail(GHOST)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new LoginCommand(GHOST, "any-password", CLIENT)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(limits).countFailedSignIn(GHOST, CLIENT);
        verify(passwordEncoder).matches("any-password", DUMMY_HASH);
        verifyNoInteractions(accessTokenIssuer);
    }
}
