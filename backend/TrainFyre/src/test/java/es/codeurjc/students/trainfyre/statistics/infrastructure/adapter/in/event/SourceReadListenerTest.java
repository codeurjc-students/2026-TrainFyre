package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.ingest.domain.SourceKind;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import es.codeurjc.students.trainfyre.statistics.application.port.in.NoteSourceReadUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.NoteSourceReadCommand;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SourceReadListenerTest {

    @ParameterizedTest
    @EnumSource(SourceKind.class)
    void shouldNoteTheReadingOfEveryKindOfSource(SourceKind kind) {
        NoteSourceReadUseCase useCase = mock(NoteSourceReadUseCase.class);
        Instant readAt = Instant.parse("2026-12-28T10:05:00Z");

        new SourceReadListener(useCase).onSourceRead(new SourceRead("renfe", kind, readAt));

        verify(useCase).execute(new NoteSourceReadCommand("renfe", es.codeurjc.students.trainfyre.statistics.domain.SourceKind.valueOf(kind.name()), readAt));
    }
}
