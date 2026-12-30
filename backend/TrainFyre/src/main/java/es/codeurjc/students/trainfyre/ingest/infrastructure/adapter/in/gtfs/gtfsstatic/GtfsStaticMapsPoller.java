package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.GtfsFeedReader;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Reports the maps of every GTFS static provider that has a {@link GtfsStaticMapMapping}, and then the timetable of the ones
 * that also have one. Each poll reads the zip of each provider in turn, so a provider that fails does
 * not stop the others and there are never two of these big files in memory; if a zip cannot be read or is not a valid feed, it
 * is logged and the next poll tries again. Both change rarely, so the delay between polls is long. Only the first of two maps
 * with the same identity is reported, so two reports do not overwrite each other on every poll.
 * <p>
 * A zip is kept when everything that is read from it is right. If the provider does not answer or its timetable is incomplete,
 * the last one that was kept says the trips of the days that were not reported. The stops are optional: a zip whose
 * stops cannot be read is kept too.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class GtfsStaticMapsPoller implements NetworkMapPoller {

    /** A map is big, some providers are slow, and it is not read again for hours. */
    private static final Duration TIMEOUT = Duration.ofMinutes(1);

    private final ReportNetworkMapUseCase reportNetworkMapUseCase;
    private final GtfsTimetableReporter timetableReporter;
    private final GtfsTimetableArchive archive;
    private final SourceStatusNoter sourceStatusNoter;
    private final GtfsFeedReader feedReader;
    private final List<GtfsStaticMapMapping> mappings;

    public GtfsStaticMapsPoller(
            ReportNetworkMapUseCase reportNetworkMapUseCase, GtfsTimetableReporter timetableReporter,
            GtfsTimetableArchive archive, SourceStatusNoter sourceStatusNoter, GtfsFeedReader feedReader, List<GtfsStaticMapMapping> mappings) {
        this.reportNetworkMapUseCase = reportNetworkMapUseCase;
        this.timetableReporter = timetableReporter;
        this.archive = archive;
        this.sourceStatusNoter = sourceStatusNoter;
        this.feedReader = feedReader;
        this.mappings = List.copyOf(mappings);
    }

    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.gtfs-static.interval:PT12H}",
            initialDelayString = "${trainfyre.ingest.gtfs-static.initial-delay:PT20S}")
    @Override
    public void poll() {
        mappings.forEach(this::poll);
    }

    private void poll(GtfsStaticMapMapping mapping) {
        Optional<byte[]> downloaded = download(mapping);
        TimetableReading reading = downloaded.map(zip -> report(mapping, zip)).orElse(TimetableReading.NOTHING);
        if (reading.complete()) {
            downloaded.ifPresent(zip -> archive.keep(mapping.provider(), zip));
        } else if (timetableReporter.hasTimetable(mapping.provider())) {
            archive.latest(mapping.provider()).ifPresent(kept -> {
                log.info("The last {} timetable that was kept is used instead", mapping.provider());
                timetableReporter.report(mapping.provider(), mapsOf(mapping, kept), kept, reading);
            });
        }
    }

    private Optional<byte[]> download(GtfsStaticMapMapping mapping) {
        try {
            return Optional.of(feedReader.read(mapping.feedUri(), TIMEOUT));
        } catch (IOException | RuntimeException e) {
            log.warn("The {} maps could not be read from {}", mapping.provider(), mapping.feedUri(), e);
            sourceStatusNoter.failed(sourceOf(mapping), SourceError.UNREACHABLE);
            return Optional.empty();
        }
    }

    private TimetableReading report(GtfsStaticMapMapping mapping, byte[] zip) {
        List<NetworkMapReported> maps = mapsOf(mapping, zip);
        maps.forEach(this::report);

        if (maps.isEmpty()) {
            sourceStatusNoter.failed(sourceOf(mapping), SourceError.INVALID);
            return TimetableReading.NOTHING;
        }

        TimetableReading reading = timetableReporter.report(mapping.provider(), maps, zip, TimetableReading.NOTHING);
        if (reading.complete()) sourceStatusNoter.good(sourceOf(mapping), lastDayOf(mapping, zip));
        else sourceStatusNoter.failed(sourceOf(mapping), SourceError.INCOMPLETE);

        return reading;
    }

    private static FeedSource sourceOf(GtfsStaticMapMapping mapping) {
        return new FeedSource(mapping.provider(), FeedKind.TIMETABLE);
    }

    /** The maps are still useful without a calendar, so not reading it only means that its last day is not known. */
    private static LocalDate lastDayOf(GtfsStaticMapMapping mapping, byte[] zip) {
        try {
            return ServiceCalendar.lastDayWithTrips(zip).orElse(null);
        } catch (IOException | RuntimeException e) {
            log.warn("The last day of the {} calendar could not be read: {}", mapping.provider(), e.toString());
            return null;
        }
    }

    private List<NetworkMapReported> mapsOf(GtfsStaticMapMapping mapping, byte[] zip) {
        try {
            GtfsStaticFeed feed = mapping.readsGeometry() ? GtfsStaticFeed.readWithGeometry(zip) : GtfsStaticFeed.read(zip);
            Set<String> reported = new HashSet<>();

            return mapping.toReports(feed.with(stopsOf(mapping, zip))).stream()
                    .filter(report -> reported.add(report.provider() + "/" + report.externalId()))
                    .toList();
        } catch (IOException | RuntimeException e) {
            log.warn("The {} maps could not be translated", mapping.provider(), e);
            return List.of();
        }
    }

    /** The maps are still useful without their stops, so not reading them only means that this report does not have them. */
    private static GtfsStops stopsOf(GtfsStaticMapMapping mapping, byte[] zip) {
        try {
            return GtfsStops.read(zip);
        } catch (IOException | RuntimeException e) {
            log.warn("The stops of the {} maps could not be read", mapping.provider(), e);
            return GtfsStops.none();
        }
    }

    private void report(NetworkMapReported report) {
        try {
            reportNetworkMapUseCase.execute(report);
        } catch (RuntimeException e) {
            log.warn("The {} map {} could not be reported", report.provider(), report.externalId(), e);
        }
    }
}
