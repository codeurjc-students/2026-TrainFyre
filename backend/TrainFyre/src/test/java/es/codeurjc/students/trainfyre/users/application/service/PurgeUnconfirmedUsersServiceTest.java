package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.out.UserDeletionPublisherPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class PurgeUnconfirmedUsersServiceTest {

    private final UserPort userPort = mock(UserPort.class);
    private final UserDeletionPublisherPort deletionPublisher = mock(UserDeletionPublisherPort.class);
    private final PurgeUnconfirmedUsersService service = new PurgeUnconfirmedUsersService(userPort, deletionPublisher);

    @Test
    void shouldDeleteTheAccountsRegisteredAtLeast24HoursAgoWithoutConfirmationAndTellWhich() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        when(userPort.deleteUnconfirmedRegisteredUpTo(NOW.minus(Duration.ofHours(24)))).thenReturn(List.of(first, second));

        assertThat(service.execute(NOW)).isEqualTo(2);

        verify(deletionPublisher).publish(new UserDeleted(first));
        verify(deletionPublisher).publish(new UserDeleted(second));
        verifyNoMoreInteractions(deletionPublisher);
    }
}
