package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.users.application.port.in.RemoveAlertMapUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.SynchronizeAlertMapUseCase;
import es.codeurjc.students.trainfyre.users.domain.AlertLine;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Keeps the copy of the maps of the network module that alerts need. Like the statistics module, it listens as the
 * events are published, because the network module also announces its maps outside a transaction when it starts.
 */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class NetworkMapListener {

    private final SynchronizeAlertMapUseCase synchronizeAlertMapUseCase;
    private final RemoveAlertMapUseCase removeAlertMapUseCase;

    @EventListener
    public void onTransportMapSynchronized(TransportMapSynchronized event) {
        List<AlertLine> lines = event.lines().stream()
                .map(line -> new AlertLine(line.lineId(), line.externalId(), line.code()))
                .toList();
        synchronizeAlertMapUseCase.execute(new AlertMap(event.mapId(), new DataSource(event.provider(), event.externalId()), event.name(),
                event.timezone(), lines));
    }

    @EventListener
    public void onTransportMapRemoved(TransportMapRemoved event) {
        removeAlertMapUseCase.execute(event.mapId());
    }
}
