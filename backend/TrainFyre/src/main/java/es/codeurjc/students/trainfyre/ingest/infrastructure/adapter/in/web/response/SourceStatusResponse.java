package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;

import java.time.Instant;
import java.time.LocalDate;

/** The state of a source. What has not happened, or does not apply to the source, is {@code null}. */
public record SourceStatusResponse(
        String provider, FeedKind kind, Instant lastReadAt, Instant lastErrorAt, SourceError lastError, LocalDate validUntil) {

    public static SourceStatusResponse from(SourceStatus status) {
        return new SourceStatusResponse(
                status.getSource().provider(), status.getSource().kind(),
                status.getLastReadAt(), status.getLastErrorAt(), status.getLastError(), status.getValidUntil());
    }
}
