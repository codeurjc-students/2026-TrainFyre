package es.codeurjc.students.trainfyre.network.domain.event;

import org.jmolecules.event.annotation.DomainEvent;

import java.util.UUID;

@DomainEvent
public record TransportMapRemoved(UUID mapId) {
}
