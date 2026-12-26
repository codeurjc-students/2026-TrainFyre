package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.scheduling;

import es.codeurjc.students.trainfyre.users.application.port.in.PurgeExpiredAlertsUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Every {@code trainfyre.users.purge-interval} (one hour by default) deletes the alerts that have expired, so an
 * account only shows the ones that still send emails.
 */
@Slf4j
@PrimaryAdapter
@Component
@RequiredArgsConstructor
public class ExpiredAlertsPurgeScheduler {

    private final PurgeExpiredAlertsUseCase purgeExpiredAlertsUseCase;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${trainfyre.users.purge-interval:PT1H}",
            initialDelayString = "${trainfyre.users.purge-interval:PT1H}")
    public void purge() {
        int deleted = purgeExpiredAlertsUseCase.execute(clock.instant());
        if (deleted > 0) log.info("Deleted {} alerts that had expired", deleted);
    }
}
