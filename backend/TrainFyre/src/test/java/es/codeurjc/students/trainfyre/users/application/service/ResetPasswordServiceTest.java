package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResetPasswordCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.InvalidPasswordRecoveryException;
import es.codeurjc.students.trainfyre.users.domain.Password;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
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

class ResetPasswordServiceTest {

    private static final ResetPasswordCommand COMMAND = new ResetPasswordCommand(TOKEN, "new-password");

    private final UserPort userPort = mock(UserPort.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final ResetPasswordService service = new ResetPasswordService(userPort, passwordEncoder, CLOCK);

    @Test
    void shouldKeepTheHashOfTheNewPasswordOfTheAccountThatAskedForTheLink() {
        User user = accountThatAskedForTheLinkAt(NOW);
        when(userPort.findByRecoveryTokenHash(TOKEN_HASH)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        service.execute(COMMAND);

        assertThat(user.getPassword()).isEqualTo(Password.chosenAt(NOW, "new-hash"));
        verify(userPort).save(user);
    }

    @Test
    void shouldRejectATokenNoAccountAskedFor() {
        when(userPort.findByRecoveryTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(COMMAND)).isInstanceOf(InvalidPasswordRecoveryException.class);
        verify(userPort, never()).save(any(User.class));
    }

    @Test
    void shouldRejectAnExpiredTokenWithoutSaving() {
        User user = accountThatAskedForTheLinkAt(NOW.minus(Password.RECOVERY_PERIOD));
        when(userPort.findByRecoveryTokenHash(TOKEN_HASH)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        assertThatThrownBy(() -> service.execute(COMMAND)).isInstanceOf(InvalidPasswordRecoveryException.class);
        verify(userPort, never()).save(any(User.class));
    }

    private static User accountThatAskedForTheLinkAt(Instant instant) {
        User user = User.reconstitute(UUID.randomUUID(), 0L, new EmailAddress("pablo@trainfyre.test"), passwordOf("hash"),
                Set.of(Role.USER), List.of(), CONFIRMED);
        user.requestPasswordRecovery(TOKEN_HASH, instant);
        return user;
    }
}
