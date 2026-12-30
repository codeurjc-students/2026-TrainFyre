package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.StopPort;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
@AllArgsConstructor
public class UpsertTransportMapService implements UpsertTransportMapUseCase {

    private final TransportMapPort transportMapPort;
    private final StopPort stopPort;
    private final MapChangeAnnouncer mapChangeAnnouncer;

    @CommandHandler
    @Override
    public UpsertResult execute(UpsertTransportMapCommand input) {
        UpsertResult result;
        try {
            result = upsert(input);
        } catch (MapAlreadyExistsException | ConcurrentMapUpdateException conflict) {
            // Another report wrote the same map at the same time: read it again and apply this one on top, once.
            result = upsert(input);
        }
        mapChangeAnnouncer.announceChangeOf(input.mapMetadata().source());

        return result;
    }

    private UpsertResult upsert(UpsertTransportMapCommand command) {
        return transportMapPort.findBySource(command.mapMetadata().source())
                .map(stored -> update(stored, command))
                .orElseGet(() -> create(command));
    }

    private UpsertResult create(UpsertTransportMapCommand command) {
        TransportMap map = TransportMap.createTransportMap(command.mapMetadata(), command.mapBounds(), command.lines(), command.now());
        transportMapPort.save(map);
        synchronizeStops(map, List.of(), command.stops());

        return UpsertResult.CREATED;
    }

    private UpsertResult update(TransportMap stored, UpsertTransportMapCommand command) {
        boolean mapChanged = stored.synchronizeWith(command.mapMetadata(), command.mapBounds(), command.lines(), command.now());
        if (mapChanged) transportMapPort.save(stored);
        boolean stopsChanged = synchronizeStops(stored, stopPort.findAllOf(stored.getId()), command.stops());

        return mapChanged || stopsChanged ? UpsertResult.UPDATED : UpsertResult.UNCHANGED;
    }

    /** Saves the stops of the map if they are not the stored ones; returns whether they changed. */
    private boolean synchronizeStops(TransportMap map, Collection<Stop> stored, Collection<Stop> reported) {
        List<Stop> stops = map.stopsOfItsLines(stored, reported);
        if (Set.copyOf(stops).equals(Set.copyOf(stored))) return false;

        stopPort.replaceAllOf(map.getId(), stops);
        return true;
    }
}
