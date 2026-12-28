package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import es.codeurjc.students.trainfyre.trips.application.port.in.TrackTripsUseCase;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@PrimaryAdapter
@AllArgsConstructor
public class TripsReportedListener {

    private final TrackTripsUseCase trackTripsUseCase;

    @EventListener
    public void onTripsReported(TripsReported event) {
    }
}
