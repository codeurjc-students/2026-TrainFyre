package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Reports the alerts that Renfe publishes in its GTFS-Realtime feed.
 */
@Component
@Profile("dev")
@PrimaryAdapter
public class RenfeAlertsPoller implements IncidencePoller {

    public RenfeAlertsPoller(ReportIncidenceUseCase reportIncidenceUseCase, GtfsAlertsFeed feed, Clock clock) {
        throw new UnsupportedOperationException();
    }

    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.renfe.interval:PT1M}",
            initialDelayString = "${trainfyre.ingest.renfe.initial-delay:PT45S}")
    @Override
    public void poll() {
        throw new UnsupportedOperationException();
    }
}
