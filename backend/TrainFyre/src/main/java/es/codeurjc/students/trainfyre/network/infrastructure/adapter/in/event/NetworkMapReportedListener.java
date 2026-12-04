package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
@PrimaryAdapter
public class NetworkMapReportedListener {

    private final UpsertTransportMapUseCase upsertTransportMapUseCase;
    private final Clock clock;

    public NetworkMapReportedListener(UpsertTransportMapUseCase upsertTransportMapUseCase, Clock clock) {
        this.upsertTransportMapUseCase = upsertTransportMapUseCase;
        this.clock = clock;
    }

    public void onNetworkMapReported(NetworkMapReported event) {
    }
}
