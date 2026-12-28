package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportSourceReadUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTripsUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.GtfsFeedReader;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.List;

/**
 * Reads where the vehicles of every provider that has a {@link GtfsTripMapping} are and when they are expected, and keeps
 * both readings. Each feed is read in turn, so one that fails does not stop the others; if it cannot be read, is not
 * a valid feed or cannot be kept, it is logged and the next poll tries again.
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
    private final Clock clock;

    public GtfsRealtimeTripsPoller(
            ArchiveFeedUseCase archiveFeedUseCase,
            ReportTripsUseCase reportTripsUseCase,
            ReportSourceReadUseCase reportSourceReadUseCase,
            GtfsFeedReader feedReader,
            List<GtfsTripMapping> mappings,
            Clock clock
    ) {
        this.archiveFeedUseCase = archiveFeedUseCase;
        this.reportTripsUseCase = reportTripsUseCase;
        this.reportSourceReadUseCase = reportSourceReadUseCase;
        this.feedReader = feedReader;
        this.mappings = List.copyOf(mappings);
        this.clock = clock;
    }

    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.gtfs-rt.trips-interval:PT20S}",
            initialDelayString = "${trainfyre.ingest.gtfs-rt.trips-initial-delay:PT30S}")
    public void poll() {
        mappings.forEach(this::poll);
    }

    private void poll(GtfsTripMapping mapping) {
        archive(new FeedSource(mapping.provider(), FeedKind.VEHICLE_POSITIONS), mapping.positionsUri());
        archive(new FeedSource(mapping.provider(), FeedKind.TRIP_UPDATES), mapping.forecastsUri());
    }

    /** The failures are logged without their trace, because a provider that is down fails several times a minute. */
    private void archive(FeedSource source, URI uri) {
        try {
            byte[] content = feedReader.read(uri, TIMEOUT);
            FeedMessage.parseFrom(content);
            archiveFeedUseCase.execute(new ArchiveFeedCommand(new FeedReading(source, clock.instant()), content));
        } catch (IOException e) {
            log.warn("The {} {} could not be read from {}: {}", source.provider(), source.kind(), uri, e.toString());
        } catch (RuntimeException e) {
            log.warn("The {} {} could not be kept: {}", source.provider(), source.kind(), e.toString());
        }
    }
}
