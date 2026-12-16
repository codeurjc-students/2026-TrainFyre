package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RemoveTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.SynchronizeTrackedMapUseCase;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@PrimaryAdapter
@AllArgsConstructor
public class TransportMapChangeListener {

    private final SynchronizeTrackedMapUseCase synchronizeTrackedMapUseCase;
    private final RemoveTrackedMapUseCase removeTrackedMapUseCase;

    @EventListener
    public void onTransportMapSynchronized(TransportMapSynchronized event) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @EventListener
    public void onTransportMapRemoved(TransportMapRemoved event) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
