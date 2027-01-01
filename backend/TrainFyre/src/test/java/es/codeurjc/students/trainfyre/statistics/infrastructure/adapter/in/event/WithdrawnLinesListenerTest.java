package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.statistics.application.port.in.WithdrawServiceDaysUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.WithdrawServiceDaysCommand;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class WithdrawnLinesListenerTest {

    @Test
    void shouldTellWhichLinesTheNewTimetableHas() {
        WithdrawServiceDaysUseCase useCase = mock(WithdrawServiceDaysUseCase.class);
        Instant importedAt = Instant.parse("2026-12-28T10:00:00Z");
        Set<LocalDate> days = Set.of(LocalDate.of(2026, 12, 28));

        new WithdrawnLinesListener(useCase).onMapTimetableReported(
                new MapTimetableReported("renfe", "10", Set.of("C5"), ZoneOffset.UTC, importedAt, days));

        verify(useCase).execute(new WithdrawServiceDaysCommand(new DataSource("renfe", "10"), Set.of("C5"), importedAt, days));
    }
}
