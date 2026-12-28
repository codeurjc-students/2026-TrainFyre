package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@SecondaryAdapter
@AllArgsConstructor
public class SpringReportPublisher implements ReportPublisherPort {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publishMap(NetworkMapReported report) {
        publish(report);
    }

    @Override
    public void publishTimetable(TimetableReported report) {
        publish(report);
    }

    @Override
    public void publishMapTimetable(MapTimetableReported report) {
        publish(report);
    }

    @Override
    public void publishIncidence(IncidenceReported report) {
        publish(report);
    }

    @Override
    public void publishTrips(TripsReported report) {
        publish(report);
    }

    @Override
    public void publishSourceRead(SourceRead report) {
        publish(report);
    }

    private void publish(Object report) {
        eventPublisher.publishEvent(Objects.requireNonNull(report, "report should not be null"));
    }
}
