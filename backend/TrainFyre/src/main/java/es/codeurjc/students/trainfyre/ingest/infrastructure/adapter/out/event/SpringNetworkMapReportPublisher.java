package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.ingest.application.port.out.NetworkMapReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@SecondaryAdapter
@AllArgsConstructor
public class SpringNetworkMapReportPublisher implements NetworkMapReportPublisherPort {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(NetworkMapReported report) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
