package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import jakarta.validation.constraints.NotNull;

import java.time.Duration;
import java.time.ZonedDateTime;

/**
 * When an incidence happened and how long it lasted, as they travel in a request. Without duration it is
 * instantaneous.
 */
public record OccurrenceRequest(@NotNull ZonedDateTime timestamp, Duration duration) {

    /**
     * @throws IllegalArgumentException if the duration is negative
     */
    public Occurrence toDomain() {
        return new Occurrence(timestamp, duration);
    }
}
