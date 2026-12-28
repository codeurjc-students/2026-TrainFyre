package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.statistics.application.port.in.WithdrawLinesUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.WithdrawLinesCommand;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MapTimetableReportedListenerTest {

    @Test
    void shouldTellWhichLinesTheNewTimetableHas() {
        WithdrawLinesUseCase useCase = mock(WithdrawLinesUseCase.class);
        Instant importedAt = Instant.parse("2026-12-28T10:00:00Z");
        Set<LocalDate> days = Set.of(LocalDate.of(2026, 12, 28));

        new MapTimetableReportedListener(useCase).onMapTimetableReported(
                new MapTimetableReported("renfe", "10", Set.of("C5"), ZoneOffset.UTC, importedAt, days));

        verify(useCase).execute(new WithdrawLinesCommand("renfe", "10", Set.of("C5"), importedAt, days));
    }
}
