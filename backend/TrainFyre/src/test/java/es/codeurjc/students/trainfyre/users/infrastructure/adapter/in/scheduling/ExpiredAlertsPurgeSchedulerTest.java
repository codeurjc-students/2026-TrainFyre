package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.scheduling;

import es.codeurjc.students.trainfyre.users.application.port.in.PurgeExpiredAlertsUseCase;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExpiredAlertsPurgeSchedulerTest {

    private final PurgeExpiredAlertsUseCase purge = mock(PurgeExpiredAlertsUseCase.class);
    private final ExpiredAlertsPurgeScheduler scheduler = new ExpiredAlertsPurgeScheduler(purge, CLOCK);

    @ParameterizedTest(name = "{0} expired alerts")
    @ValueSource(ints = {0, 2})
    void shouldPurgeTheExpiredAlertsAtTheCurrentInstant(int deleted) {
        when(purge.execute(NOW)).thenReturn(deleted);

        scheduler.purge();

        verify(purge).execute(NOW);
    }
}
