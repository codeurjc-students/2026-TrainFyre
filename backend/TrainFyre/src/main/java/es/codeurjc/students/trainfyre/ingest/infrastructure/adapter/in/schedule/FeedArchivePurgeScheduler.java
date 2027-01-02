package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.ingest.application.port.in.PurgeFeedArchiveUseCase;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Once a day deletes the readings that are not needed any more or do not fit. It has to list them all, and they are thousands a
 * day. The first time is an hour after the start, so a server that is restarted every day purges too.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
@AllArgsConstructor
public class FeedArchivePurgeScheduler {

    private final PurgeFeedArchiveUseCase purgeFeedArchiveUseCase;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${trainfyre.feed-archive.purge-interval:P1D}",
            initialDelayString = "${trainfyre.feed-archive.purge-initial-delay:PT1H}")
    public void purge() {
        try {
            int deleted = purgeFeedArchiveUseCase.execute(clock.instant());
            if (deleted > 0) log.info("{} readings of the providers have been deleted", deleted);
        } catch (RuntimeException e) {
            log.warn("The readings of the providers could not be purged; the next run tries again", e);
        }
    }
}
