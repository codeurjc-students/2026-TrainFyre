package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.users.application.port.in.RemoveAlertMapUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.SynchronizeAlertMapUseCase;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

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
        throw new UnsupportedOperationException("not implemented yet");
    }

    @EventListener
    public void onTransportMapRemoved(TransportMapRemoved event) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
