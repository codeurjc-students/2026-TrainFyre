package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.network.application.port.out.MapChangePublisherPort;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Publishes the changes of the maps as Spring events, which the listeners of the other modules receive in the
 * thread and the transaction of the caller.
 */
@Component
@SecondaryAdapter
@AllArgsConstructor
public class SpringMapChangePublisher implements MapChangePublisherPort {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publishSynchronized(TransportMapSynchronized event) {
        Objects.requireNonNull(event, "synchronized map should not be null");
        eventPublisher.publishEvent(event);
    }

    @Override
    public void publishRemoved(TransportMapRemoved event) {
        Objects.requireNonNull(event, "removed map should not be null");
        eventPublisher.publishEvent(event);
    }
}
