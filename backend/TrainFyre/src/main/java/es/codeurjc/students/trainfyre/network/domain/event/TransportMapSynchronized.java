package es.codeurjc.students.trainfyre.network.domain.event;

import org.jmolecules.event.annotation.DomainEvent;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@DomainEvent
public record TransportMapSynchronized(UUID mapId, String provider, String externalId, ZoneId timezone, List<SynchronizedLine> lines) {
}
