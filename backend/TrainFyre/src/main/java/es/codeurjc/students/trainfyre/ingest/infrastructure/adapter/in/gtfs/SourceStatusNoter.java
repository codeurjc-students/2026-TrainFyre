package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs;

import com.google.protobuf.InvalidProtocolBufferException;
import es.codeurjc.students.trainfyre.ingest.application.port.in.NoteSourceReadingUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.NoteSourceReadingCommand;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceReading;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Notes how each reading of the providers ended. The reading goes on when it cannot be noted, so that is only logged.
 */
@Slf4j
@Component
@Profile({"dev", "prod"})
@AllArgsConstructor
public class SourceStatusNoter {

    private final NoteSourceReadingUseCase noteSourceReadingUseCase;
    private final Clock clock;

    /** A good reading of a source without a calendar. */
    public void good(FeedSource source) {
        good(source, clock.instant());
    }

    /** A good reading of a source that tells the hour of its data, so one that repeats the same data for hours is not up to date. */
    public void good(FeedSource source, Instant observedAt) {
        note(source, new SourceReading.Good(observedAt, null));
    }

    /** A good reading, with the last day of its calendar or {@code null} if it is not known. */
    public void good(FeedSource source, LocalDate validUntil) {
        note(source, new SourceReading.Good(clock.instant(), validUntil));
    }

    /** A reading of a GTFS-Realtime feed that could not be received or is not a feed. */
    public void failed(FeedSource source, IOException cause) {
        failed(source, cause instanceof InvalidProtocolBufferException ? SourceError.INVALID : SourceError.UNREACHABLE);
    }

    public void failed(FeedSource source, SourceError error) {
        note(source, new SourceReading.Failed(clock.instant(), error));
    }

    private void note(FeedSource source, SourceReading reading) {
        try {
            noteSourceReadingUseCase.execute(new NoteSourceReadingCommand(source, reading));
        } catch (RuntimeException e) {
            log.warn("The state of the {} {} could not be noted: {}", source.provider(), source.kind(), e.toString());
        }
    }
}
