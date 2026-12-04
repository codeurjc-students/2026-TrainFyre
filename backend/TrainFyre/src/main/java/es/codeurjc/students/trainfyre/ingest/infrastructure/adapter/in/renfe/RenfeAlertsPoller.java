package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reports the alerts that Renfe publishes in its GTFS-Realtime feed, for every region of Spain. Alerts about a
 * map the system does not have are reported as well. Alerts that inform about stops and no route are skipped,
 * because without a line there is no network to affect. If the feed cannot be read or is not valid, the poll is
 * logged and ends; the next one tries again. The feed sometimes repeats an alert id with different content;
 * only the first is reported, so two reports do not overwrite each other on every poll.
 */
@Slf4j
@Component
@Profile("dev")
@PrimaryAdapter
public class RenfeAlertsPoller implements IncidencePoller {

    private final ReportIncidenceUseCase reportIncidenceUseCase;
    private final GtfsAlertsFeed feed;
    private final GtfsAlertsParser parser = new GtfsAlertsParser();
    private final RenfeAlertTranslator translator;

    public RenfeAlertsPoller(ReportIncidenceUseCase reportIncidenceUseCase, GtfsAlertsFeed feed, Clock clock) {
        this.reportIncidenceUseCase = reportIncidenceUseCase;
        this.feed = feed;
        this.translator = new RenfeAlertTranslator(clock);
    }

    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.renfe.interval:PT1M}",
            initialDelayString = "${trainfyre.ingest.renfe.initial-delay:PT45S}")
    @Override
    public void poll() {
        List<GtfsAlert> alerts;
        try {
            alerts = parser.parse(feed.read());
        } catch (IOException | IllegalArgumentException e) {
            log.warn("The Renfe alerts could not be read", e);
            return;
        }

        Set<String> reported = new HashSet<>();
        alerts.stream()
                .flatMap(alert -> translator.translate(alert).stream())
                .filter(report -> reported.add(report.externalId()))
                .forEach(this::report);
    }

    private void report(IncidenceReported report) {
        try {
            reportIncidenceUseCase.execute(report);
        } catch (RuntimeException e) {
            log.warn("The Renfe incidence {} could not be reported", report.externalId(), e);
        }
    }
}
