package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.GetLatestFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GtfsTimetableArchiveTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-27T07:20:00Z"), ZoneOffset.UTC);
    private static final FeedSource SOURCE = new FeedSource("renfe", FeedKind.TIMETABLE);
    private static final byte[] ZIP = {1, 2, 3};
    private static final IllegalStateException STORAGE_DOWN = new IllegalStateException("the storage is down");

    @Mock
    private ArchiveFeedUseCase archiveFeedUseCase;
    @Mock
    private GetLatestFeedUseCase getLatestFeedUseCase;
    private GtfsTimetableArchive archive;

    @BeforeEach
    void setUp() {
        archive = new GtfsTimetableArchive(archiveFeedUseCase, getLatestFeedUseCase, CLOCK);
    }

    @Test
    void shouldKeepTheZipAsTheTimetableOfItsProvider() {
        archive.keep("renfe", ZIP);

        ArgumentCaptor<ArchiveFeedCommand> captor = ArgumentCaptor.forClass(ArchiveFeedCommand.class);
        verify(archiveFeedUseCase).execute(captor.capture());
        assertThat(captor.getValue().getReading()).isEqualTo(new FeedReading(SOURCE, CLOCK.instant()));
        assertThat(captor.getValue().getContent()).isSameAs(ZIP);
    }

    @Test
    void shouldNotFailWhenTheZipCannotBeKept() {
        when(archiveFeedUseCase.execute(any())).thenThrow(STORAGE_DOWN);

        assertThatCode(() -> archive.keep("renfe", ZIP)).doesNotThrowAnyException();
    }

    @Test
    void shouldReturnTheLastTimetableOfTheProvider() {
        when(getLatestFeedUseCase.execute(SOURCE)).thenReturn(Optional.of(ZIP));

        assertThat(archive.latest("renfe")).containsSame(ZIP);
    }

    @Test
    void shouldReturnNothingWhenTheLastTimetableCannotBeRead() {
        when(getLatestFeedUseCase.execute(SOURCE)).thenThrow(STORAGE_DOWN);

        assertThat(archive.latest("renfe")).isEmpty();
    }
}
