package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.network.application.port.out.MapChangePublisherPort;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@SecondaryAdapter
@AllArgsConstructor
public class SpringMapChangePublisher implements MapChangePublisherPort {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publishSynchronized(TransportMapSynchronized event) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public void publishRemoved(TransportMapRemoved event) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
