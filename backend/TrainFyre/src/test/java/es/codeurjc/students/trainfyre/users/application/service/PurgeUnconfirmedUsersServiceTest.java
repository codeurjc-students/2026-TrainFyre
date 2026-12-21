package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PurgeUnconfirmedUsersServiceTest {

    private final UserPort userPort = mock(UserPort.class);
    private final PurgeUnconfirmedUsersService service = new PurgeUnconfirmedUsersService(userPort);

    @Test
    void shouldDeleteTheAccountsRegisteredAtLeast24HoursAgoWithoutConfirmationAndTellHowMany() {
        when(userPort.deleteUnconfirmedRegisteredUpTo(NOW.minus(Duration.ofHours(24)))).thenReturn(3);

        assertThat(service.execute(NOW)).isEqualTo(3);
    }
}
