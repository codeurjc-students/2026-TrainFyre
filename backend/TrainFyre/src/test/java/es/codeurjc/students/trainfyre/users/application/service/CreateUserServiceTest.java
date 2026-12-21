package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.CreateUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreateUserServiceTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");

    private static final String PASSWORD_HASH = "encoded-password-for-test";

    private final UserPort userPort = mock(UserPort.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    private final CreateUserService service =
            new CreateUserService(userPort, passwordEncoder);

    @Test
    void shouldSaveUserWithEncodedPasswordAndReturnItsId() {
        // Given
        CreateUserCommand command =
                new CreateUserCommand(PABLO, "valid-password");

        when(passwordEncoder.encode(command.password()))
                .thenReturn(PASSWORD_HASH);

        // When
        UUID result = service.execute(command);

        // Then
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userPort).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertAll(
                () -> assertNotNull(savedUser.getId()),
                () -> assertEquals(savedUser.getId(), result),
                () -> assertEquals(command.email(), savedUser.getEmail()),
                () -> assertEquals(PASSWORD_HASH, savedUser.getPassword()),
                () -> assertTrue(savedUser.getAlertSubscriptions().isEmpty())
        );
    }

    @Test
    void shouldPropagateExceptionWhenSavingFails() {
        // Given
        CreateUserCommand command =
                new CreateUserCommand(PABLO, "valid-password");

        when(passwordEncoder.encode(command.password()))
                .thenReturn(PASSWORD_HASH);

        RuntimeException persistenceFailure =
                new RuntimeException("Could not save user");

        doThrow(persistenceFailure)
                .when(userPort)
                .save(any(User.class));

        // When
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.execute(command)
        );

        // Then
        assertSame(persistenceFailure, thrown);
    }

    @Test
    void shouldPropagateEncodingFailureWithoutSaving() {
        // Given
        CreateUserCommand command =
                new CreateUserCommand(PABLO, "valid-password");

        RuntimeException encodingFailure =
                new RuntimeException("Could not encode password");

        when(passwordEncoder.encode(command.password()))
                .thenThrow(encodingFailure);

        // When
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.execute(command)
        );

        // Then
        assertSame(encodingFailure, thrown);
        verify(userPort, never()).save(any(User.class));
    }
}
