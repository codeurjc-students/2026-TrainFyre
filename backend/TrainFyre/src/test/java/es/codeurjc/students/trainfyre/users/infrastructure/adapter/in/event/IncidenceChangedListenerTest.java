package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import es.codeurjc.students.trainfyre.users.application.port.in.NotifyIncidenceUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand.IncidenceLines;
import es.codeurjc.students.trainfyre.users.domain.IncidenceSummary;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class IncidenceChangedListenerTest {

    private final NotifyIncidenceUseCase notify = mock(NotifyIncidenceUseCase.class);
    private final IncidenceChangedListener listener = new IncidenceChangedListener(notify);

    @Test
    void shouldNotifyTheRidersAboutTheChangedIncidence() {
        UUID id = UUID.randomUUID();
        Instant start = Instant.parse("2026-12-28T07:30:00Z");
        Instant end = start.plusSeconds(1800);

        listener.onIncidenceChanged(new IncidenceChanged(id, 2L,
                new IncidenceChanged.Lines("renfe", "madrid", List.of("C1", "C2")), start, end, true,
                new IncidenceChanged.Details("Avería", "Tren averiado", "LOW", "OTHER")));

        verify(notify).execute(new NotifyIncidenceCommand(id, 2L,
                new IncidenceLines(new DataSource("renfe", "madrid"), List.of("C1", "C2")), start, end, true,
                new IncidenceSummary("Avería", "Tren averiado", "LOW", "OTHER")));
    }
}
