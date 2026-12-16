package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class UpsertTransportMapService implements UpsertTransportMapUseCase {

    private final TransportMapPort transportMapPort;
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
        transportMapPort.save(TransportMap.createTransportMap(command.mapMetadata(), command.mapBounds(), command.lines(), command.now()));

        return UpsertResult.CREATED;
    }

    private UpsertResult update(TransportMap stored, UpsertTransportMapCommand command) {
        if (!stored.synchronizeWith(command.mapMetadata(), command.mapBounds(), command.lines(), command.now())) {
            return UpsertResult.UNCHANGED;
        }

        transportMapPort.save(stored);

        return UpsertResult.UPDATED;
    }
}
