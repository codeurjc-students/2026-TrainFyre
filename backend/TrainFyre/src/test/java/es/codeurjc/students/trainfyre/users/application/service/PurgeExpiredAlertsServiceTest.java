package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import org.junit.jupiter.api.Test;

import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PurgeExpiredAlertsServiceTest {

    private final UserPort userPort = mock(UserPort.class);
    private final PurgeExpiredAlertsService service = new PurgeExpiredAlertsService(userPort);

    @Test
    void shouldDeleteTheAlertsExpiredBeforeNowAndTellHowMany() {
        when(userPort.deleteAlertsExpiredBefore(NOW)).thenReturn(3);

        assertThat(service.execute(NOW)).isEqualTo(3);
    }
}
