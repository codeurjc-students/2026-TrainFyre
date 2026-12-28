package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.NoteSourceReadCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.SourceCoveragePort;
import es.codeurjc.students.trainfyre.statistics.application.service.NoteSourceReadService;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverage;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverageId;
import es.codeurjc.students.trainfyre.statistics.domain.SourceKind;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NoteSourceReadServiceTest {

    private static final NoteSourceReadCommand AT_TEN =
            new NoteSourceReadCommand("renfe", SourceKind.TRIPS, Instant.parse("2026-12-28T10:05:00Z"));
    private static final SourceCoverageId ID = new SourceCoverageId("renfe", SourceKind.TRIPS, LocalDate.of(2026, 12, 28));

    private final SourceCoveragePort port = mock(SourceCoveragePort.class);

    private SourceCoverage saved() {
        ArgumentCaptor<SourceCoverage> captor = ArgumentCaptor.forClass(SourceCoverage.class);
        verify(port).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void shouldStartTheUtcDayOfTheSourceWithItsFirstReading() {
        when(port.findById(ID)).thenReturn(Optional.empty());

        new NoteSourceReadService(port).execute(AT_TEN);

        assertThat(saved().getId()).isEqualTo(ID);
        assertThat(saved().getHours()).containsExactly(10);
    }

    @Test
    void shouldAddANewHourToTheOnesOfTheDay() {
        when(port.findById(ID)).thenReturn(Optional.of(SourceCoverage.reconstitute(ID, List.of(9))));

        new NoteSourceReadService(port).execute(AT_TEN);

        assertThat(saved().getHours()).containsExactly(9, 10);
    }

    @Test
    void shouldNotWriteAnHourThatIsAlreadyNotedBecauseTheTrainsAreReadSeveralTimesAMinute() {
        when(port.findById(ID)).thenReturn(Optional.of(SourceCoverage.reconstitute(ID, List.of(10))));

        new NoteSourceReadService(port).execute(AT_TEN);

        verify(port, never()).save(any());
    }
}
