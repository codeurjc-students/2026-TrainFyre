package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import es.codeurjc.students.trainfyre.users.application.port.in.command.DeleteUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserDeletionPublisherPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.WrongCurrentPasswordException;
import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CURRENT_PASSWORD;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DeleteUserServiceTest {

    private static final UUID USER_ID = UUID.fromString("73a06591-345c-4eae-9f49-dfeef592a148");
    private static final String PASSWORD_HASH = "hash-for-test";

    private final UserPort userPort = mock(UserPort.class);
    private final UserDeletionPublisherPort deletionPublisher = mock(UserDeletionPublisherPort.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final AccountAttemptLimits limits = mock(AccountAttemptLimits.class);
    private final DeleteUserService service =
            new DeleteUserService(userPort, new CurrentPasswordCheck(passwordEncoder, limits), deletionPublisher);

    @BeforeEach
    void setUp() {
        when(userPort.findById(USER_ID, User.class)).thenReturn(User.reconstitute(USER_ID, 0L,
                new EmailAddress("pablo@trainfyre.test"), passwordOf(PASSWORD_HASH), Set.of(Role.USER), List.of(), CONFIRMED));
        when(passwordEncoder.matches(CURRENT_PASSWORD, PASSWORD_HASH)).thenReturn(true);
    }

    @Test
    void shouldDeleteTheAccountAndThenTellIt() {
        service.execute(deletionWith(CURRENT_PASSWORD));

        InOrder order = inOrder(userPort, deletionPublisher);
        order.verify(userPort).delete(USER_ID);
        order.verify(deletionPublisher).publish(new UserDeleted(USER_ID));
        verify(limits, never()).countWrongPassword(any());
    }

    @Test
    void shouldKeepTheAccountAndCountTheAttemptWhenThePasswordIsAnother() {
        DeleteUserCommand command = deletionWith("another-password");

        assertThatThrownBy(() -> service.execute(command)).isInstanceOf(WrongCurrentPasswordException.class);

        verify(limits).countWrongPassword(USER_ID);
        verify(userPort, never()).delete(any());
        verifyNoInteractions(deletionPublisher);
    }

    @Test
    void shouldNotCheckThePasswordWhenThereWereTooManyWrongOnes() {
        TooManyAttemptsException tooMany = new TooManyAttemptsException(Duration.ofMinutes(5));
        doThrow(tooMany).when(limits).assertCanCheckPassword(USER_ID);
        DeleteUserCommand command = deletionWith(CURRENT_PASSWORD);

        assertThatThrownBy(() -> service.execute(command)).isSameAs(tooMany);

        verifyNoInteractions(passwordEncoder, deletionPublisher);
        verify(userPort, never()).delete(any());
    }

    @Test
    void shouldPropagateExceptionWithoutTellingItWhenDeletingFails() {
        RuntimeException persistenceFailure = new RuntimeException("Could not delete user");
        when(userPort.delete(USER_ID)).thenThrow(persistenceFailure);
        DeleteUserCommand command = deletionWith(CURRENT_PASSWORD);

        assertThatThrownBy(() -> service.execute(command)).isSameAs(persistenceFailure);

        verifyNoInteractions(deletionPublisher);
    }

    private static DeleteUserCommand deletionWith(String password) {
        return new DeleteUserCommand(new AuthenticatedUser(USER_ID, Set.of(Role.USER)), USER_ID, password);
    }
}
