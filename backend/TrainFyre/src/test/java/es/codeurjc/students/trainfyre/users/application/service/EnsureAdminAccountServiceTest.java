package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.application.port.in.command.EnsureAdminAccountCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnsureAdminAccountServiceTest {

    private static final EmailAddress ADMIN = new EmailAddress("admin@trainfyre.test");
    private static final EnsureAdminAccountCommand COMMAND = new EnsureAdminAccountCommand(ADMIN, "a-long-password");

    @Mock
    private UserPort userPort;

    @Mock
    private PasswordEncoder passwordEncoder;

    private EnsureAdminAccountService service;

    @BeforeEach
    void setUp() {
        service = new EnsureAdminAccountService(userPort, passwordEncoder, CLOCK);
    }

    @Test
    void shouldCreateAConfirmedAdministratorWithTheHashedPasswordWhenNoAccountHasTheEmail() {
        when(userPort.existsByEmail(ADMIN)).thenReturn(false);
        when(passwordEncoder.encode("a-long-password")).thenReturn("hash");

        boolean created = service.execute(COMMAND);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userPort).save(saved.capture());
        assertThat(created).isTrue();
        assertThat(saved.getValue().getEmail()).isEqualTo(ADMIN);
        assertThat(saved.getValue().getPassword().hash()).isEqualTo("hash");
        assertThat(saved.getValue().getRoles()).containsExactly(Role.ADMIN);
        assertThat(saved.getValue().getVerification().confirmed()).isTrue();
        assertThat(saved.getValue().getVerification().registeredAt()).isEqualTo(NOW);
    }

    @Test
    void shouldLeaveTheAccountUntouchedWhenOneAlreadyHasTheEmail() {
        when(userPort.existsByEmail(ADMIN)).thenReturn(true);

        assertThat(service.execute(COMMAND)).isFalse();

        verify(userPort, never()).save(any());
    }
}
