package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMapPort;
import es.codeurjc.students.trainfyre.users.domain.AlertLine;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AlertMapServicesTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");

    private final AlertMapPort alertMapPort = mock(AlertMapPort.class);

    @Test
    void shouldKeepTheCopyOfASynchronizedMap() {
        AlertMap map = new AlertMap(MAP_ID, new DataSource("renfe", "madrid"), "Cercanías Madrid", ZoneId.of("Europe/Madrid"),
                List.of(new AlertLine(1L, "C1", "C1")));

        assertThat(new SynchronizeAlertMapService(alertMapPort).execute(map)).isNull();

        verify(alertMapPort).save(map);
    }

    @Test
    void shouldForgetARemovedMap() {
        assertThat(new RemoveAlertMapService(alertMapPort).execute(MAP_ID)).isNull();

        verify(alertMapPort).deleteById(MAP_ID);
    }
}
