package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ConfirmEmailCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.EmailAlreadyRegisteredException;
import es.codeurjc.students.trainfyre.users.domain.InvalidEmailConfirmationException;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN_HASH;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConfirmEmailServiceTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final EmailAddress NEW_EMAIL = new EmailAddress("new@trainfyre.test");
    private static final ConfirmEmailCommand COMMAND = new ConfirmEmailCommand(TOKEN);

    private final UserPort userPort = mock(UserPort.class);
    private final ConfirmEmailService service = new ConfirmEmailService(userPort, CLOCK);

    @Test
    void shouldConfirmTheNewAccountWaitingWithTheTokenAndSaveIt() {
        User user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW.minusSeconds(60));
        when(userPort.findByPendingTokenHash(TOKEN_HASH)).thenReturn(Optional.of(user));

        service.execute(COMMAND);

        assertThat(user.canReceiveAlerts()).isTrue();
        verify(userPort).save(user);
    }

    @Test
    void shouldMoveAConfirmedAccountToTheNewAddressItWaitsFor() {
        User user = confirmedUserChangingTo(NEW_EMAIL);
        when(userPort.findByPendingTokenHash(TOKEN_HASH)).thenReturn(Optional.of(user));

        service.execute(COMMAND);

        assertThat(user.getEmail()).isEqualTo(NEW_EMAIL);
        verify(userPort).save(user);
    }

    @Test
    void shouldRejectATokenNoAccountWaitsWith() {
        when(userPort.findByPendingTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(COMMAND)).isInstanceOf(InvalidEmailConfirmationException.class);

        verify(userPort, never()).save(any(User.class));
    }

    @Test
    void shouldRejectAnExpiredTokenWithoutSaving() {
        User user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW.minus(Duration.ofHours(24)));
        when(userPort.findByPendingTokenHash(TOKEN_HASH)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.execute(COMMAND)).isInstanceOf(InvalidEmailConfirmationException.class);

        verify(userPort, never()).save(any(User.class));
    }

    @Test
    void shouldRejectMovingToAnAddressAnotherAccountTookMeanwhile() {
        User user = confirmedUserChangingTo(NEW_EMAIL);
        when(userPort.findByPendingTokenHash(TOKEN_HASH)).thenReturn(Optional.of(user));
        when(userPort.existsByEmail(NEW_EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> service.execute(COMMAND)).isInstanceOf(EmailAlreadyRegisteredException.class);

        assertThat(user.getEmail()).isEqualTo(PABLO);
        verify(userPort, never()).save(any(User.class));
    }

    private static User confirmedUserChangingTo(EmailAddress newEmail) {
        User user = User.reconstitute(UUID.randomUUID(), 0L, PABLO, passwordOf("password-hash"), Set.of(Role.USER), List.of(),
                CONFIRMED);
        user.requestEmailChange(newEmail, TOKEN_HASH, NOW.minusSeconds(60));
        return user;
    }
}
