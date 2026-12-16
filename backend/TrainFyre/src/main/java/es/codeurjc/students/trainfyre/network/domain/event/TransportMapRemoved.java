package es.codeurjc.students.trainfyre.network.domain.event;

import org.jmolecules.event.annotation.DomainEvent;

import java.util.Objects;
import java.util.UUID;

/**
 * A map no longer exists in the network module.
 *
 * @throws NullPointerException if the map id is {@code null}
 */
@DomainEvent
public record TransportMapRemoved(UUID mapId) {

    public TransportMapRemoved {
        Objects.requireNonNull(mapId, "map id should not be null");
    }
}
