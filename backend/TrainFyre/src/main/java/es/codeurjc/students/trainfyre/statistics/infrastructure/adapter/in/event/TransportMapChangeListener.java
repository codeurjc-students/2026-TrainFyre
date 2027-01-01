package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RemoveTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.SynchronizeTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RemoveTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Turns the events of the network module into what statistics know about its maps. It runs in the thread and
 * transaction of whoever publishes the event, so a failure reaches the publisher.
 */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class TransportMapChangeListener {

    private final SynchronizeTrackedMapUseCase synchronizeTrackedMapUseCase;
    private final RemoveTrackedMapUseCase removeTrackedMapUseCase;

    @EventListener
    public void onTransportMapSynchronized(TransportMapSynchronized event) {
        TrackedMap map = TrackedMap.of(
                event.mapId(), new DataSource(event.provider(), event.externalId()),
                event.timezone(),
                event.lines().stream().map(line -> new TrackedLine(line.lineId(), line.externalId(), line.code())).toList());

        synchronizeTrackedMapUseCase.execute(new SynchronizeTrackedMapCommand(map));
    }

    @EventListener
    public void onTransportMapRemoved(TransportMapRemoved event) {
        removeTrackedMapUseCase.execute(new RemoveTrackedMapCommand(event.mapId()));
    }
}
