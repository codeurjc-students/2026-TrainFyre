package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.out.MapChangePublisherPort;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Tells the rest of the system that a map changed or was removed. A changed map is read again from the port, because
 * the lines that were just saved only have their ids once they are loaded, and it is announced with all its lines
 * ordered by id.
 */
@Component
@AllArgsConstructor
public class MapChangeAnnouncer {

    private final TransportMapPort transportMapPort;
    private final MapChangePublisherPort mapChangePublisherPort;

    /**
     * @throws NullPointerException if {@code mapId} is {@code null}
     * @throws MapNotFoundException if no map has the id, as {@link TransportMapPort#findById} is expected to do
     */
    public void announceChangeOf(UUID mapId) {
        Objects.requireNonNull(mapId, "map id should not be null");

        announce(transportMapPort.findById(mapId, TransportMap.class));
    }

    /**
     * @throws NullPointerException if {@code source} is {@code null}
     * @throws MapNotFoundException if no map has the source
     */
    public void announceChangeOf(DataSource source) {
        Objects.requireNonNull(source, "source should not be null");

        announce(transportMapPort.findBySource(source)
                .orElseThrow(() -> new MapNotFoundException("no map has the source " + source)));
    }

    /**
     * Announces a map that was just loaded, so it is not read again.
     *
     * @throws NullPointerException if {@code map} is {@code null}
     */
    public void announceChangeOf(TransportMap map) {
        Objects.requireNonNull(map, "map should not be null");

        announce(map);
    }

    /**
     * @throws NullPointerException if {@code mapId} is {@code null}
     */
    public void announceRemovalOf(UUID mapId) {
        Objects.requireNonNull(mapId, "map id should not be null");

        mapChangePublisherPort.publishRemoved(new TransportMapRemoved(mapId));
    }

    private void announce(TransportMap map) {
        DataSource source = map.getMapMetadata().source();
        List<SynchronizedLine> lines = map.lines().stream()
                .map(line -> new SynchronizedLine(line.getId().value(), line.getExternalId(), line.getName().shortName()))
                .sorted(Comparator.comparing(SynchronizedLine::lineId))
                .toList();

        mapChangePublisherPort.publishSynchronized(new TransportMapSynchronized(
                map.getId().value(), source.provider(), source.externalId(), map.getMapMetadata().name(),
                map.getMapMetadata().timezone(), lines));
    }
}
