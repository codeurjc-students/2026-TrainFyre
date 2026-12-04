package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.simulated;


import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;


@Component
@Profile("dev")
@PrimaryAdapter
@AllArgsConstructor
public class SimulatedIncidencePoller {

    private final ReportIncidenceUseCase reportIncidenceUseCase;
    private final Clock clock;

    public void poll(){

    }

}
