package es.codeurjc.students.trainfyre.ingest.domain.status;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Whether a source is up to date: its last good reading, with the last day of its calendar if it has one, and its last error,
 * which is kept after the source works again. What has not happened yet is {@code null}.
 */
@AggregateRoot
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SourceStatus {

    @Identity
    private final FeedSource source;
    private final Instant lastReadAt;
    private final Instant lastErrorAt;
    private final SourceError lastError;
    private final LocalDate validUntil;

    public static SourceStatus of(FeedSource source) {
        return reconstitute(source, null, null, null, null);
    }

    public static SourceStatus reconstitute(
            FeedSource source, Instant lastReadAt, Instant lastErrorAt, SourceError lastError, LocalDate validUntil) {
        return new SourceStatus(Objects.requireNonNull(source, "source should not be null"), lastReadAt, lastErrorAt, lastError, validUntil);
    }

    /** The status of the source once another reading has ended. */
    public SourceStatus after(SourceReading reading) {
        return switch (reading) {
            case SourceReading.Good good -> new SourceStatus(source, good.at(), lastErrorAt, lastError, good.validUntil());
            case SourceReading.Failed failed -> new SourceStatus(source, lastReadAt, failed.at(), failed.error(), validUntil);
        };
    }
}
