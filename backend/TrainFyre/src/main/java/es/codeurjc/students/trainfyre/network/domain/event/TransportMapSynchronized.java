package es.codeurjc.students.trainfyre.network.domain.event;

import org.jmolecules.event.annotation.DomainEvent;

import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * A map exists in the network module as described here, with the ids that the module gave to the map and to every
 * line that has one. It carries the whole map, so whoever listens can create what it does not know and update what
 * it does, and it is sent again whenever the map or its lines change. The lines are copied and cannot be modified.
 *
 * @throws NullPointerException if any value, or any line, is {@code null}
 * @throws IllegalArgumentException if the provider or the external id is blank, or two lines share a line id or an
 *         external id
 */
@DomainEvent
public record TransportMapSynchronized(UUID mapId, String provider, String externalId, String name, ZoneId timezone,
                                       List<SynchronizedLine> lines) {

    public TransportMapSynchronized {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(provider, "provider should not be null");
        if (provider.isBlank()) throw new IllegalArgumentException("provider should not be blank");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        Objects.requireNonNull(name, "name should not be null");
        if (name.isBlank()) throw new IllegalArgumentException("name should not be blank");
        Objects.requireNonNull(timezone, "timezone should not be null");
        Objects.requireNonNull(lines, "lines should not be null");
        lines = List.copyOf(lines);
        requireDistinctLines(lines);
    }

    private static void requireDistinctLines(List<SynchronizedLine> lines) {
        Set<Long> lineIds = new HashSet<>();
        Set<String> externalIds = new HashSet<>();
        for (SynchronizedLine line : lines) {
            if (!lineIds.add(line.lineId())) throw new IllegalArgumentException("line ids should not be repeated: " + line.lineId());
            if (!externalIds.add(line.externalId())) throw new IllegalArgumentException("line external ids should not be repeated: " + line.externalId());
        }
    }
}
