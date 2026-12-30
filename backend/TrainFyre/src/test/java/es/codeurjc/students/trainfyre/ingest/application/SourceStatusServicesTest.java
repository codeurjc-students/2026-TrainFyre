package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.command.NoteSourceReadingCommand;
import es.codeurjc.students.trainfyre.ingest.application.port.in.query.GetSourceStatusesQuery;
import es.codeurjc.students.trainfyre.ingest.application.port.out.SourceStatusPort;
import es.codeurjc.students.trainfyre.ingest.application.service.GetSourceStatusesService;
import es.codeurjc.students.trainfyre.ingest.application.service.NoteSourceReadingService;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceReading;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SourceStatusServicesTest {

    private static final FeedSource ALERTS = new FeedSource("renfe", FeedKind.ALERTS);
    private static final Instant NOON = Instant.parse("2026-12-30T12:00:00Z");

    @Mock
    private SourceStatusPort sourceStatusPort;

    private static SourceStatus statusOf(FeedSource source) {
        return SourceStatus.reconstitute(source, NOON, null, null, null);
    }

    private SourceStatus savedAfter(SourceReading reading) {
        new NoteSourceReadingService(sourceStatusPort).execute(new NoteSourceReadingCommand(ALERTS, reading));

        ArgumentCaptor<SourceStatus> captor = ArgumentCaptor.forClass(SourceStatus.class);
        verify(sourceStatusPort).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void shouldStartTheStatusOfASourceWithItsFirstReading() {
        when(sourceStatusPort.findBySource(ALERTS)).thenReturn(Optional.empty());

        assertThat(savedAfter(new SourceReading.Good(NOON, null))).usingRecursiveComparison().isEqualTo(statusOf(ALERTS));
    }

    @Test
    void shouldAddTheReadingToWhatWasKnownOfTheSource() {
        when(sourceStatusPort.findBySource(ALERTS)).thenReturn(Optional.of(statusOf(ALERTS)));

        assertThat(savedAfter(new SourceReading.Failed(NOON.plusSeconds(60), SourceError.INVALID))).usingRecursiveComparison()
                .isEqualTo(SourceStatus.reconstitute(ALERTS, NOON, NOON.plusSeconds(60), SourceError.INVALID, null));
    }

    @Test
    void shouldReturnTheSourcesInOrderOfProviderAndKind() {
        SourceStatus metro = statusOf(new FeedSource("metro-madrid", FeedKind.TIMETABLE));
        SourceStatus renfeTimetable = statusOf(new FeedSource("renfe", FeedKind.TIMETABLE));
        when(sourceStatusPort.findAll()).thenReturn(List.of(renfeTimetable, statusOf(ALERTS), metro));

        assertThat(new GetSourceStatusesService(sourceStatusPort).execute(new GetSourceStatusesQuery()))
                .extracting(SourceStatus::getSource)
                .containsExactly(metro.getSource(), ALERTS, renfeTimetable.getSource());
    }
}
