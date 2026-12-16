package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.network.application.port.in.AnnounceAllMapsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.AnnounceAllMapsCommand;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Announces every stored map when the application is ready, so the modules that keep a copy of the network know the
 * maps that were stored before this run, even if no provider reports them again. A failure is logged and does not
 * stop the application: the next change of a map announces it again.
 */
@Slf4j
@Component
@PrimaryAdapter
@AllArgsConstructor
public class MapAnnouncementOnStartup {

    private final AnnounceAllMapsUseCase announceAllMapsUseCase;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        try {
            int announced = announceAllMapsUseCase.execute(new AnnounceAllMapsCommand());
            log.info("{} stored maps announced at startup", announced);
        } catch (RuntimeException failure) {
            log.error("The stored maps could not be announced at startup", failure);
        }
    }
}
