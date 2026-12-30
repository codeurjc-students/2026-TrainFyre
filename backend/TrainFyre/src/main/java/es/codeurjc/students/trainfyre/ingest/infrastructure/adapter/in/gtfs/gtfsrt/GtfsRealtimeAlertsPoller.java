package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportSourceReadUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.SourceKind;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.GtfsFeedReader;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;

/**
 * Reports the alerts of every GTFS-Realtime provider that has a {@link GtfsAlertMapping}. Each poll reads the
 * feed of each provider in turn, so a provider that fails does not stop the others; if a feed cannot be read or
 * is not a valid feed, it is logged and the poll of that provider ends, and the next poll tries again. Some feeds
 * repeat an alert id, once for each line; {@link RepeatedAlerts} joins them.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class GtfsRealtimeAlertsPoller implements IncidencePoller {

    /** Short, because the next reading is only a minute away. */
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    private final ReportIncidenceUseCase reportIncidenceUseCase;
    private final ReportSourceReadUseCase reportSourceReadUseCase;
    private final GtfsFeedReader feedReader;
    private final List<GtfsAlertMapping> mappings;
    private final SourceStatusNoter sourceStatusNoter;
    private final Clock clock;

    public GtfsRealtimeAlertsPoller(
            ReportIncidenceUseCase reportIncidenceUseCase,
            ReportSourceReadUseCase reportSourceReadUseCase,
            GtfsFeedReader feedReader,
            List<GtfsAlertMapping> mappings,
            SourceStatusNoter sourceStatusNoter,
            Clock clock
    ) {
        this.reportIncidenceUseCase = reportIncidenceUseCase;
        this.reportSourceReadUseCase = reportSourceReadUseCase;
        this.feedReader = feedReader;
        this.mappings = List.copyOf(mappings);
        this.sourceStatusNoter = sourceStatusNoter;
        this.clock = clock;
    }

    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.gtfs-rt.interval:PT1M}",
            initialDelayString = "${trainfyre.ingest.gtfs-rt.initial-delay:PT45S}")
    @Override
    public void poll() {
        mappings.forEach(this::poll);
    }

    private void poll(GtfsAlertMapping mapping) {
        FeedSource source = new FeedSource(mapping.provider(), FeedKind.ALERTS);
        FeedMessage feed;
        try {
            feed = FeedMessage.parseFrom(feedReader.read(mapping.feedUri(), TIMEOUT));
        } catch (IOException e) {
            log.warn("The {} alerts could not be read from {}", mapping.provider(), mapping.feedUri(), e);
            sourceStatusNoter.failed(source, e);
            return;
        }

        List<IncidenceReported> reports = feed.getEntityList().stream()
                .filter(FeedEntity::hasAlert)
                .flatMap(entity -> reportsOf(mapping, entity).stream())
                .toList();
        RepeatedAlerts.join(reports).forEach(report -> report(mapping, report));
        noteReading(mapping);
        sourceStatusNoter.good(source);
    }

    private static List<IncidenceReported> reportsOf(GtfsAlertMapping mapping, FeedEntity entity) {
        try {
            return mapping.toReports(entity.getId(), entity.getAlert());
        } catch (RuntimeException e) {
            log.warn("The {} alert {} could not be translated", mapping.provider(), entity.getId(), e);
            return List.of();
        }
    }

    private void report(GtfsAlertMapping mapping, IncidenceReported report) {
        try {
            reportIncidenceUseCase.execute(report);
        } catch (RuntimeException e) {
            log.warn("The {} incidence {} could not be reported", mapping.provider(), report.externalId(), e);
        }
    }

    /** Also when there are no alerts: it is what tells that there are no incidences from not knowing it. */
    private void noteReading(GtfsAlertMapping mapping) {
        try {
            reportSourceReadUseCase.execute(new SourceRead(mapping.provider(), SourceKind.INCIDENCES, clock.instant()));
        } catch (RuntimeException e) {
            log.warn("The reading of the {} alerts could not be noted", mapping.provider(), e);
        }
    }
}
