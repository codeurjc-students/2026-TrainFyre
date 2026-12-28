package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.trips.application.port.in.CloseServiceDaysUseCase;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Every {@code trainfyre.trips.closing.interval} (one hour by default) tells how the trips of every stored day went and deletes
 * the ones that are not kept any more. After a start it runs before the statistics cycle, which needs the days complete.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
@AllArgsConstructor
public class ServiceDaysScheduler {

    private final CloseServiceDaysUseCase closeServiceDaysUseCase;
    private final Clock clock;

    @Scheduled(
            fixedDelayString = "${trainfyre.trips.closing.interval:PT1H}",
            initialDelayString = "${trainfyre.trips.closing.initial-delay:PT2M}")
    public void closeServiceDays() {
        try {
            int deleted = closeServiceDaysUseCase.execute(clock.instant());
            if (deleted > 0) log.info("{} old trips have been deleted", deleted);
        } catch (RuntimeException e) {
            log.warn("The service days could not be closed; the next run tries again", e);
        }
    }
}
