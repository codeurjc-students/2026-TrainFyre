package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;

import java.time.Duration;
import java.time.ZonedDateTime;

/**
 * When an incidence happened and how long it lasted, as they travel in a request.
 */
public record OccurrenceRequest(ZonedDateTime timestamp, Duration duration) {

    public Occurrence toDomain() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
