package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.PurgeFeedArchiveUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import es.codeurjc.students.trainfyre.ingest.application.service.PurgeFeedArchiveService;
import es.codeurjc.students.trainfyre.ingest.domain.archive.ArchivedFeed;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedRetention;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PurgeFeedArchiveServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-27T12:00:00Z");
    private static final FeedReading OLD = positionsRead(Duration.ofDays(8));
    private static final FeedReading RECENT = positionsRead(Duration.ofDays(1));

    @Mock
    private FeedArchivePort archive;
    private PurgeFeedArchiveUseCase purgeFeedArchiveUseCase;

    @BeforeEach
    void setUp() {
        purgeFeedArchiveUseCase = new PurgeFeedArchiveService(archive, new FeedRetention(7, 100));
    }

    private static FeedReading positionsRead(Duration ago) {
        return new FeedReading(new FeedSource("renfe", FeedKind.VEHICLE_POSITIONS), NOW.minus(ago));
    }

    @Test
    void shouldDeleteTheExpiredReadingsAndTellHowMany() {
        when(archive.findAll()).thenReturn(List.of(new ArchivedFeed(RECENT, 1), new ArchivedFeed(OLD, 1)));

        assertThat(purgeFeedArchiveUseCase.execute(NOW)).isEqualTo(1);

        verify(archive).deleteAll(List.of(OLD));
    }

    @Test
    void shouldNotAskTheStorageToDeleteWhenNothingHasExpired() {
        when(archive.findAll()).thenReturn(List.of(new ArchivedFeed(RECENT, 1)));

        assertThat(purgeFeedArchiveUseCase.execute(NOW)).isZero();

        verify(archive, never()).deleteAll(any());
    }
}
