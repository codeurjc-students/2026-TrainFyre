package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.GetLatestFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Optional;

/**
 * The zips with the timetable of each provider that were kept. The reading of the providers goes on when the storage fails, so
 * its failures are only logged.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
@AllArgsConstructor
public class GtfsTimetableArchive {

    private final ArchiveFeedUseCase archiveFeedUseCase;
    private final GetLatestFeedUseCase getLatestFeedUseCase;
    private final Clock clock;

    public void keep(String provider, byte[] zip) {
        try {
            archiveFeedUseCase.execute(new ArchiveFeedCommand(new FeedReading(sourceOf(provider), clock.instant()), zip));
        } catch (RuntimeException e) {
            log.warn("The {} timetable could not be kept", provider, e);
        }
    }

    /** The last zip that was kept, or empty if there is none or it cannot be read. */
    public Optional<byte[]> latest(String provider) {
        try {
            return getLatestFeedUseCase.execute(sourceOf(provider));
        } catch (RuntimeException e) {
            log.warn("The last {} timetable could not be read from the storage", provider, e);
            return Optional.empty();
        }
    }

    private static FeedSource sourceOf(String provider) {
        return new FeedSource(provider, FeedKind.TIMETABLE);
    }
}
