package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.ingest.application.port.out.IncidenceReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@SecondaryAdapter
@AllArgsConstructor
public class SpringIncidenceReportPublisher implements IncidenceReportPublisherPort {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(IncidenceReported report) {
        Objects.requireNonNull(report, "incidence report should not be null");
        eventPublisher.publishEvent(report);
    }
}
