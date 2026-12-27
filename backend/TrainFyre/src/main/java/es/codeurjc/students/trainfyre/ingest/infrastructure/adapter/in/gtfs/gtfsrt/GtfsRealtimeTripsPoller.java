package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.GtfsFeedReader;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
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

    private final ArchiveFeedUseCase archiveFeedUseCase;
    private final GtfsFeedReader feedReader;
    private final List<GtfsTripMapping> mappings;
    private final Clock clock;

    public GtfsRealtimeTripsPoller(
            ArchiveFeedUseCase archiveFeedUseCase, GtfsFeedReader feedReader, List<GtfsTripMapping> mappings, Clock clock) {
        this.archiveFeedUseCase = archiveFeedUseCase;
        this.feedReader = feedReader;
        this.mappings = List.copyOf(mappings);
        this.clock = clock;
    }

    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.gtfs-rt.trips-interval:PT20S}",
            initialDelayString = "${trainfyre.ingest.gtfs-rt.trips-initial-delay:PT30S}")
    public void poll() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
