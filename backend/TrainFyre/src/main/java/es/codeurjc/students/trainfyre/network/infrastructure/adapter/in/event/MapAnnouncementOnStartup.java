package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.network.application.port.in.AnnounceAllMapsUseCase;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@PrimaryAdapter
@AllArgsConstructor
public class MapAnnouncementOnStartup {

    private final AnnounceAllMapsUseCase announceAllMapsUseCase;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
