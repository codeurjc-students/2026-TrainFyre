package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import es.codeurjc.students.trainfyre.ingest.application.service.ArchiveFeedService;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArchiveFeedServiceTest {

    private static final FeedSource POSITIONS = new FeedSource("renfe", FeedKind.VEHICLE_POSITIONS);
    private static final FeedSource TIMETABLE = new FeedSource("renfe", FeedKind.TIMETABLE);
    private static final Instant READ_AT = Instant.parse("2026-12-27T16:22:25Z");
    private static final Instant NEXT = READ_AT.plusSeconds(20);
    private static final Instant LATER = NEXT.plusSeconds(20);

    @Mock
    private FeedArchivePort archive;
    private ArchiveFeedUseCase archiveFeedUseCase;

    @BeforeEach
    void setUp() {
        archiveFeedUseCase = new ArchiveFeedService(archive);
    }

    private static byte[] bytes(String content) {
        return content.getBytes(StandardCharsets.UTF_8);
    }

    private void read(FeedSource source, Instant readAt, String content) {
        archiveFeedUseCase.execute(new ArchiveFeedCommand(new FeedReading(source, readAt), bytes(content)));
    }

    @Test
    void shouldKeepTheFirstReadingOfASource() {
        read(POSITIONS, READ_AT, "a");

        verify(archive).save(new FeedReading(POSITIONS, READ_AT), bytes("a"));
    }

    @Test
    void shouldKeepOnlyTheReadingsThatDifferFromThePreviousOne() {
        read(POSITIONS, READ_AT, "a");
        read(POSITIONS, NEXT, "a");
        read(POSITIONS, LATER, "b");

        verify(archive).save(new FeedReading(POSITIONS, READ_AT), bytes("a"));
        verify(archive, never()).save(new FeedReading(POSITIONS, NEXT), bytes("a"));
        verify(archive).save(new FeedReading(POSITIONS, LATER), bytes("b"));
    }

    @Test
    void shouldKeepAReadingThatGoesBackToAnEarlierContent() {
        read(TIMETABLE, READ_AT, "a");
        read(TIMETABLE, NEXT, "b");
        read(TIMETABLE, LATER, "a");

        verify(archive).save(new FeedReading(TIMETABLE, LATER), bytes("a"));
    }

    @Test
    void shouldCompareEachSourceWithItself() {
        read(POSITIONS, READ_AT, "a");
        read(TIMETABLE, READ_AT, "a");

        verify(archive).save(new FeedReading(POSITIONS, READ_AT), bytes("a"));
        verify(archive).save(new FeedReading(TIMETABLE, READ_AT), bytes("a"));
    }

    @Test
    void shouldCompareTheFirstReadingAfterARestartWithTheLastOneKept() {
        when(archive.findLatestContent(TIMETABLE)).thenReturn(Optional.of(bytes("a")));

        read(TIMETABLE, READ_AT, "a");
        read(TIMETABLE, NEXT, "b");

        verify(archive, never()).save(new FeedReading(TIMETABLE, READ_AT), bytes("a"));
        verify(archive).save(new FeedReading(TIMETABLE, NEXT), bytes("b"));
        verify(archive, times(1)).findLatestContent(TIMETABLE);
    }

    @Test
    void shouldKeepTheReadingWhenTheLastOneKeptIsDamagedAndNotAskForItAgain() {
        when(archive.findLatestContent(POSITIONS)).thenThrow(new IllegalStateException("damaged"));

        read(POSITIONS, READ_AT, "a");
        read(POSITIONS, NEXT, "a");

        verify(archive).save(new FeedReading(POSITIONS, READ_AT), bytes("a"));
        verify(archive, never()).save(new FeedReading(POSITIONS, NEXT), bytes("a"));
        verify(archive, times(1)).findLatestContent(POSITIONS);
    }

    @Test
    void shouldTryAgainWithTheNextReadingWhenOneCouldNotBeKept() {
        IllegalStateException failure = new IllegalStateException("the storage is down");
        doThrow(failure).doNothing().when(archive).save(any(), any());

        assertThatThrownBy(() -> read(TIMETABLE, READ_AT, "a")).isSameAs(failure);
        read(TIMETABLE, NEXT, "a");

        verify(archive).save(new FeedReading(TIMETABLE, NEXT), bytes("a"));
    }

    @Test
    void shouldAskTheStorageAgainAfterAFailureBecauseTheReadingMayHaveBeenKept() {
        when(archive.findLatestContent(TIMETABLE)).thenReturn(Optional.empty(), Optional.of(bytes("b")));
        doNothing().doThrow(new IllegalStateException("no answer in time")).doNothing().when(archive).save(any(), any());

        read(TIMETABLE, READ_AT, "a");
        assertThatThrownBy(() -> read(TIMETABLE, NEXT, "b")).isInstanceOf(IllegalStateException.class);
        read(TIMETABLE, LATER, "a");

        verify(archive).save(new FeedReading(TIMETABLE, LATER), bytes("a"));
    }
}
