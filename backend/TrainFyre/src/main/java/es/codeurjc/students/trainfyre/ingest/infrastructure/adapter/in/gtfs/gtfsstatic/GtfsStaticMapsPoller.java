package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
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
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reports the maps of every GTFS static provider that has a {@link GtfsStaticMapMapping}, and then the timetable of the ones
 * that also have a {@link GtfsTimetableMapping}. Each poll reads the zip of each provider in turn, so a provider that fails does
 * not stop the others and there are never two of these big files in memory; if a zip cannot be read or is not a valid feed, it
 * is logged and the next poll tries again. Both change rarely, so the delay between polls is long. Only the first of two maps
 * with the same identity is reported, so two reports do not overwrite each other on every poll.
 * <p>
 * A zip is kept when everything that is read from it is right. If the provider does not answer or its timetable is incomplete,
 * the last one that was kept is reported, because it still says the trips of the next days.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class GtfsStaticMapsPoller implements NetworkMapPoller {

    /** A map is big, some providers are slow, and it is not read again for hours. */
    private static final Duration TIMEOUT = Duration.ofMinutes(1);

    private final ReportNetworkMapUseCase reportNetworkMapUseCase;
    private final ReportTimetableUseCase reportTimetableUseCase;
    private final GtfsTimetableArchive archive;
    private final GtfsFeedReader feedReader;
    private final List<GtfsStaticMapMapping> mappings;
    private final Map<String, GtfsTimetableMapping> timetableMappings;
    private final Clock clock;

    public GtfsStaticMapsPoller(
            ReportNetworkMapUseCase reportNetworkMapUseCase, ReportTimetableUseCase reportTimetableUseCase,
            GtfsTimetableArchive archive, GtfsFeedReader feedReader,
            List<GtfsStaticMapMapping> mappings, List<GtfsTimetableMapping> timetableMappings, Clock clock) {
        this.reportNetworkMapUseCase = reportNetworkMapUseCase;
        this.reportTimetableUseCase = reportTimetableUseCase;
        this.archive = archive;
        this.feedReader = feedReader;
        this.mappings = List.copyOf(mappings);
        this.timetableMappings = timetableMappings.stream().collect(Collectors.toMap(GtfsTimetableMapping::provider, Function.identity()));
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
        Optional<byte[]> downloaded = download(mapping);
        if (downloaded.isPresent() && report(mapping, downloaded.get())) {
            archive.keep(mapping.provider(), downloaded.get());
        } else if (timetableMappings.containsKey(mapping.provider())) {
            archive.latest(mapping.provider()).ifPresent(kept -> {
                log.info("The last {} timetable that was kept is used instead", mapping.provider());
                reportTimetable(mapping, mapsOf(mapping, kept), kept);
            });
        }
    }

    private Optional<byte[]> download(GtfsStaticMapMapping mapping) {
        try {
            return Optional.of(feedReader.read(mapping.feedUri(), TIMEOUT));
        } catch (IOException | RuntimeException e) {
            log.warn("The {} maps could not be read from {}", mapping.provider(), mapping.feedUri(), e);
            return Optional.empty();
        }
    }

    /** Reports the maps and the timetable of the zip; returns whether it has everything that it should have. */
    private boolean report(GtfsStaticMapMapping mapping, byte[] zip) {
        List<NetworkMapReported> maps = mapsOf(mapping, zip);
        maps.forEach(this::report);

        return !maps.isEmpty() && reportTimetable(mapping, maps, zip);
    }

    private List<NetworkMapReported> mapsOf(GtfsStaticMapMapping mapping, byte[] zip) {
        try {
            GtfsStaticFeed feed = mapping.readsGeometry() ? GtfsStaticFeed.readWithGeometry(zip) : GtfsStaticFeed.read(zip);
            Set<String> reported = new HashSet<>();

            return mapping.toReports(feed).stream()
                    .filter(report -> reported.add(report.provider() + "/" + report.externalId()))
                    .toList();
        } catch (IOException | RuntimeException e) {
            log.warn("The {} maps could not be translated", mapping.provider(), e);
            return List.of();
        }
    }

    /** Returns whether the timetable could be read; a provider that has none has nothing to read. */
    private boolean reportTimetable(GtfsStaticMapMapping mapping, List<NetworkMapReported> maps, byte[] zip) {
        GtfsTimetableMapping timetableMapping = timetableMappings.get(mapping.provider());
        if (timetableMapping == null) return true;

        Instant importedAt = clock.instant();
        try {
            new GtfsTimetableReader(timetableMapping, maps, importedAt).read(zip).forEach(this::report);
            return true;
        } catch (IOException | RuntimeException e) {
            log.warn("The {} timetable could not be translated", mapping.provider(), e);
            return false;
        }
    }

    private void report(NetworkMapReported report) {
        try {
            reportNetworkMapUseCase.execute(report);
        } catch (RuntimeException e) {
            log.warn("The {} map {} could not be reported", report.provider(), report.externalId(), e);
        }
    }

    private void report(TimetableReported report) {
        try {
            reportTimetableUseCase.execute(report);
        } catch (RuntimeException e) {
            log.warn("The {} timetable of the line {}/{} on {} could not be reported",
                    report.provider(), report.mapExternalId(), report.lineExternalId(), report.serviceDate(), e);
        }
    }
}
