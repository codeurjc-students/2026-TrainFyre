package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportSourceReadUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTripsUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.domain.SourceKind;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.GtfsFeedReader;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads where the vehicles of every provider that has a {@link GtfsTripMapping} are and when they are expected, reports what
 * both feeds say of each map and keeps them. Each feed is read in turn, so one that fails does not stop the others; if it
 * cannot be read, is not a valid feed, or cannot be reported or kept, it is logged and the next poll tries again.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class GtfsRealtimeTripsPoller {

    /** Short, because the feeds are small and are read again in seconds. */
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final ArchiveFeedUseCase archiveFeedUseCase;
    private final ReportTripsUseCase reportTripsUseCase;
    private final ReportSourceReadUseCase reportSourceReadUseCase;
    private final GtfsFeedReader feedReader;
    private final List<GtfsTripMapping> mappings;
    private final SourceStatusNoter sourceStatusNoter;
    private final Clock clock;
    private final Map<FeedSource, Instant> lastObserved = new ConcurrentHashMap<>();
    private final Map<FeedSource, ConfirmedForecasts> confirmedForecasts = new ConcurrentHashMap<>();

    public GtfsRealtimeTripsPoller(
            ArchiveFeedUseCase archiveFeedUseCase,
            ReportTripsUseCase reportTripsUseCase,
            ReportSourceReadUseCase reportSourceReadUseCase,
            GtfsFeedReader feedReader,
            List<GtfsTripMapping> mappings,
            SourceStatusNoter sourceStatusNoter,
            Clock clock
    ) {
        this.archiveFeedUseCase = archiveFeedUseCase;
        this.reportTripsUseCase = reportTripsUseCase;
        this.reportSourceReadUseCase = reportSourceReadUseCase;
        this.feedReader = feedReader;
        this.mappings = List.copyOf(mappings);
        this.sourceStatusNoter = sourceStatusNoter;
        this.clock = clock;
    }

    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.gtfs-rt.trips-interval:PT20S}",
            initialDelayString = "${trainfyre.ingest.gtfs-rt.trips-initial-delay:PT30S}")
    public void poll() {
        mappings.forEach(this::poll);
    }

    private void poll(GtfsTripMapping mapping) {
        read(new FeedSource(mapping.provider(), FeedKind.VEHICLE_POSITIONS), mapping.positionsUri(), mapping);
        read(new FeedSource(mapping.provider(), FeedKind.TRIP_UPDATES), mapping.forecastsUri(), mapping);
    }

    /** The failures are logged without their trace, because a provider that is down fails several times a minute. */
    private void read(FeedSource source, URI uri, GtfsTripMapping mapping) {
        byte[] content;
        FeedMessage feed;
        try {
            content = feedReader.read(uri, TIMEOUT);
            feed = FeedMessage.parseFrom(content);
        } catch (IOException e) {
            log.warn("The {} {} could not be read from {}: {}", source.provider(), source.kind(), uri, e.toString());
            sourceStatusNoter.failed(source, e);
            return;
        }

        Instant readAt = clock.instant();
        report(source, feed, observedAt(feed, readAt), mapping);
        attempt(source, "kept", () -> archiveFeedUseCase.execute(new ArchiveFeedCommand(new FeedReading(source, readAt), content)));
    }

    /** The hour of the feed, or the one of the reading if the feed does not say it or says one that has not come. */
    private static Instant observedAt(FeedMessage feed, Instant readAt) {
        long written = feed.getHeader().getTimestamp();

        return written <= 0 || written > readAt.getEpochSecond() ? readAt : Instant.ofEpochSecond(written);
    }

    /** A feed whose hour does not advance says nothing new, so it is not reported again. */
    private void report(FeedSource source, FeedMessage feed, Instant observedAt, GtfsTripMapping mapping) {
        Instant last = lastObserved.get(source);
        if (last != null && !observedAt.isAfter(last)) return;
        lastObserved.put(source, observedAt);
        sourceStatusNoter.good(source, observedAt);

        Map<String, List<TripReport>> reports = confirmedForecasts.computeIfAbsent(source, key -> new ConfirmedForecasts())
                .of(GtfsTripReports.byMap(feed, mapping));
        reports.forEach((map, ofTheMap) -> attempt(source, "reported",
                () -> reportTripsUseCase.execute(new TripsReported(source.provider(), map, observedAt, ofTheMap))));
        if (source.kind() == FeedKind.VEHICLE_POSITIONS && !reports.isEmpty()) {
            attempt(source, "noted", () -> reportSourceReadUseCase.execute(new SourceRead(source.provider(), SourceKind.TRIPS, observedAt)));
        }
    }

    private static void attempt(FeedSource source, String done, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            log.warn("The {} {} could not be {}: {}", source.provider(), source.kind(), done, e.toString());
        }
    }
}
