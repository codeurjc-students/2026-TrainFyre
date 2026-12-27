package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.users.application.port.in.command.DeleteUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserDeletionPublisherPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeleteUserServiceTest {

    private final UserPort userPort = mock(UserPort.class);
    private final UserDeletionPublisherPort deletionPublisher = mock(UserDeletionPublisherPort.class);
    private final DeleteUserService service = new DeleteUserService(userPort, deletionPublisher);

    @Test
    void shouldDeleteTheAccountAndThenTellIt() {
        // Given
        UUID userId =
                UUID.fromString("73a06591-345c-4eae-9f49-dfeef592a148");

        DeleteUserCommand command = new DeleteUserCommand(
                new AuthenticatedUser(userId, Set.of(Role.USER)), userId
        );

        // When
        Void result = service.execute(command);

        // Then
        InOrder order = inOrder(userPort, deletionPublisher);
        order.verify(userPort).delete(userId);
        order.verify(deletionPublisher).publish(new UserDeleted(userId));
        assertNull(result);
    }

    @Test
    void shouldPropagateExceptionWithoutTellingItWhenDeletingFails() {
        // Given
        UUID userId =
                UUID.fromString("73a06591-345c-4eae-9f49-dfeef592a148");

        DeleteUserCommand command = new DeleteUserCommand(
                new AuthenticatedUser(userId, Set.of(Role.USER)), userId
        );

        RuntimeException persistenceFailure =
                new RuntimeException("Could not delete user");

        when(userPort.delete(userId)).thenThrow(persistenceFailure);

        // When
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.execute(command)
        );

        // Then
        assertSame(persistenceFailure, thrown);
        verifyNoInteractions(deletionPublisher);
    }
}
