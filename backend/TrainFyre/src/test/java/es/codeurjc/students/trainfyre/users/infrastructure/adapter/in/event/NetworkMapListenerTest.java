package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.users.application.port.in.RemoveAlertMapUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.SynchronizeAlertMapUseCase;
import es.codeurjc.students.trainfyre.users.domain.AlertLine;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NetworkMapListenerTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private final SynchronizeAlertMapUseCase synchronize = mock(SynchronizeAlertMapUseCase.class);
    private final RemoveAlertMapUseCase remove = mock(RemoveAlertMapUseCase.class);
    private final NetworkMapListener listener = new NetworkMapListener(synchronize, remove);

    @Test
    void shouldKeepTheMapWithItsNameZoneAndLineCodes() {
        listener.onTransportMapSynchronized(new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Cercanías Madrid",
                MADRID, List.of(new SynchronizedLine(1L, "C1", "C1"), new SynchronizedLine(2L, "C2", "Ramal"))));

        verify(synchronize).execute(new AlertMap(MAP_ID, new DataSource("renfe", "madrid"), "Cercanías Madrid", MADRID,
                List.of(new AlertLine(1L, "C1", "C1"), new AlertLine(2L, "C2", "Ramal"))));
    }

    @Test
    void shouldForgetARemovedMap() {
        listener.onTransportMapRemoved(new TransportMapRemoved(MAP_ID));

        verify(remove).execute(MAP_ID);
    }
}
