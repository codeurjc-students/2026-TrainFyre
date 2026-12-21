package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.scheduling;

import es.codeurjc.students.trainfyre.users.application.port.in.PurgeUnconfirmedUsersUseCase;
import org.junit.jupiter.api.Test;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UnconfirmedUsersPurgeSchedulerTest {

    private final PurgeUnconfirmedUsersUseCase purge = mock(PurgeUnconfirmedUsersUseCase.class);
    private final UnconfirmedUsersPurgeScheduler scheduler = new UnconfirmedUsersPurgeScheduler(purge, CLOCK);

    @Test
    void shouldPurgeTheAccountsNotConfirmedInTimeAtTheCurrentInstant() {
        when(purge.execute(NOW)).thenReturn(2);

        scheduler.purge();

        verify(purge).execute(NOW);
    }
}
