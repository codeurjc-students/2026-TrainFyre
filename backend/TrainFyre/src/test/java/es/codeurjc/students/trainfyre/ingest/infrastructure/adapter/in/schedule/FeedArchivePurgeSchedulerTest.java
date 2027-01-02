package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.ingest.application.port.in.PurgeFeedArchiveUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FeedArchivePurgeSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-12-27T12:00:00Z");

    private final PurgeFeedArchiveUseCase purge = mock(PurgeFeedArchiveUseCase.class);
    private final FeedArchivePurgeScheduler scheduler = new FeedArchivePurgeScheduler(purge, Clock.fixed(NOW, ZoneOffset.UTC));

    @ParameterizedTest(name = "{0} expired readings")
    @ValueSource(ints = {0, 2})
    void shouldPurgeTheArchiveAtTheCurrentInstant(int deleted) {
        when(purge.execute(NOW)).thenReturn(deleted);

        scheduler.purge();

        verify(purge).execute(NOW);
    }

    @Test
    void shouldNotFailWhenTheStorageDoesNotAnswer() {
        when(purge.execute(NOW)).thenThrow(new IllegalStateException("the storage is down"));

        assertThatCode(scheduler::purge).doesNotThrowAnyException();
    }

    /** The first one does not wait for a day: a server that is restarted every day would never purge. */
    @Test
    void shouldPurgeAnHourAfterTheStartAndThenOnceADay() throws NoSuchMethodException {
        Scheduled schedule = FeedArchivePurgeScheduler.class.getMethod("purge").getAnnotation(Scheduled.class);

        assertThat(schedule.initialDelayString()).isEqualTo("${trainfyre.feed-archive.purge-initial-delay:PT1H}");
        assertThat(schedule.fixedDelayString()).isEqualTo("${trainfyre.feed-archive.purge-interval:P1D}");
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfiles() {
        assertThat(FeedArchivePurgeScheduler.class.getAnnotation(Profile.class).value()).containsExactlyInAnyOrder("dev", "prod");
    }
}
