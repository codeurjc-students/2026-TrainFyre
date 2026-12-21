package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.scheduling;

import es.codeurjc.students.trainfyre.users.application.port.in.PurgeUnconfirmedUsersUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Every {@code trainfyre.users.purge-interval} (one hour by default) deletes the accounts that did not confirm
 * their address in time, so nobody keeps someone else's address in the system.
 */
@Slf4j
@PrimaryAdapter
@Component
@RequiredArgsConstructor
public class UnconfirmedUsersPurgeScheduler {

    private final PurgeUnconfirmedUsersUseCase purgeUnconfirmedUsersUseCase;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${trainfyre.users.purge-interval:PT1H}",
            initialDelayString = "${trainfyre.users.purge-interval:PT1H}")
    public void purge() {
        int deleted = purgeUnconfirmedUsersUseCase.execute(clock.instant());
        if (deleted > 0) log.info("Deleted {} accounts that did not confirm their email in time", deleted);
    }
}
