package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.trips.application.port.in.DeleteOldTripsUseCase;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Every {@code trainfyre.trips.delete-interval} (one hour by default) deletes the trips whose detail is not kept any more.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
@AllArgsConstructor
public class OldTripsScheduler {

    private final DeleteOldTripsUseCase deleteOldTripsUseCase;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${trainfyre.trips.delete-interval:PT1H}", initialDelayString = "${trainfyre.trips.delete-interval:PT1H}")
    public void deleteOldTrips() {
        try {
            int deleted = deleteOldTripsUseCase.execute(clock.instant());
            if (deleted > 0) log.info("{} old trips have been deleted", deleted);
        } catch (RuntimeException e) {
            log.warn("The old trips could not be deleted; the next run tries again", e);
        }
    }
}
