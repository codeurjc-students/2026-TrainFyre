package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.GtfsFeedReader;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reports the maps of every GTFS static provider that has a {@link GtfsStaticMapMapping}. Each poll reads the zip
 * of each provider in turn, so a provider that fails does not stop the others; if a zip cannot be read or is not a
 * valid feed, it is logged and the poll of that provider ends, and the next poll tries again. Maps change rarely,
 * so the delay between polls is long. Only the first of two maps with the same identity is reported, so two
 * reports do not overwrite each other on every poll. A zip that has maps is also kept, because it is the timetable of the
 * provider; the maps are reported although it cannot be kept.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class GtfsStaticMapsPoller implements NetworkMapPoller {

    /** A map is big, some providers are slow, and it is not read again for hours. */
    private static final Duration TIMEOUT = Duration.ofMinutes(1);

    private final ReportNetworkMapUseCase reportNetworkMapUseCase;
    private final ArchiveFeedUseCase archiveFeedUseCase;
    private final GtfsFeedReader feedReader;
    private final List<GtfsStaticMapMapping> mappings;
    private final Clock clock;

    public GtfsStaticMapsPoller(
            ReportNetworkMapUseCase reportNetworkMapUseCase, ArchiveFeedUseCase archiveFeedUseCase, GtfsFeedReader feedReader,
            List<GtfsStaticMapMapping> mappings, Clock clock) {
        this.reportNetworkMapUseCase = reportNetworkMapUseCase;
        this.archiveFeedUseCase = archiveFeedUseCase;
        this.feedReader = feedReader;
        this.mappings = List.copyOf(mappings);
        this.clock = clock;
    }

    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.gtfs-static.interval:PT12H}",
            initialDelayString = "${trainfyre.ingest.gtfs-static.initial-delay:PT20S}")
    @Override
    public void poll() {
        mappings.forEach(this::poll);
    }

    private void poll(GtfsStaticMapMapping mapping) {
        List<NetworkMapReported> reports = reportsOf(mapping);

        Set<String> reported = new HashSet<>();
        reports.stream()
                .filter(report -> reported.add(report.provider() + "/" + report.externalId()))
                .forEach(report -> report(mapping, report));
    }

    private List<NetworkMapReported> reportsOf(GtfsStaticMapMapping mapping) {
        try {
            byte[] zip = feedReader.read(mapping.feedUri(), TIMEOUT);
            GtfsStaticFeed feed = mapping.readsGeometry() ? GtfsStaticFeed.readWithGeometry(zip) : GtfsStaticFeed.read(zip);
            List<NetworkMapReported> reports = mapping.toReports(feed);
            if (!reports.isEmpty()) archive(mapping, zip);
            return reports;
        } catch (IOException e) {
            log.warn("The {} maps could not be read from {}", mapping.provider(), mapping.feedUri(), e);
        } catch (RuntimeException e) {
            log.warn("The {} maps could not be translated", mapping.provider(), e);
        }
        return List.of();
    }

    private void archive(GtfsStaticMapMapping mapping, byte[] zip) {
        try {
            FeedReading reading = new FeedReading(new FeedSource(mapping.provider(), FeedKind.TIMETABLE), clock.instant());
            archiveFeedUseCase.execute(new ArchiveFeedCommand(reading, zip));
        } catch (RuntimeException e) {
            log.warn("The {} timetable could not be kept", mapping.provider(), e);
        }
    }

    private void report(GtfsStaticMapMapping mapping, NetworkMapReported report) {
        try {
            reportNetworkMapUseCase.execute(report);
        } catch (RuntimeException e) {
            log.warn("The {} map {} could not be reported", mapping.provider(), report.externalId(), e);
        }
    }
}
