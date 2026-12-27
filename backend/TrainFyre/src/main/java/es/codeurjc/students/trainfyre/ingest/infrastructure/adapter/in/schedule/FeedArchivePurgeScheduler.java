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
 * Every {@code trainfyre.feed-archive.purge-interval} (one hour by default) deletes the readings that are not needed any
 * more or do not fit.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
@AllArgsConstructor
public class FeedArchivePurgeScheduler {

    private final PurgeFeedArchiveUseCase purgeFeedArchiveUseCase;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${trainfyre.feed-archive.purge-interval:PT1H}",
            initialDelayString = "${trainfyre.feed-archive.purge-interval:PT1H}")
    public void purge() {
        try {
            int deleted = purgeFeedArchiveUseCase.execute(clock.instant());
            if (deleted > 0) log.info("{} readings of the providers have been deleted", deleted);
        } catch (RuntimeException e) {
            log.warn("The readings of the providers could not be purged; the next run tries again", e);
        }
    }
}
