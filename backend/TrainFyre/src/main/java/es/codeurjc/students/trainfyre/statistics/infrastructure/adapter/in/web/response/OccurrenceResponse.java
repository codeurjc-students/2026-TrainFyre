package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;

import java.time.Duration;
import java.time.ZonedDateTime;

public record OccurrenceResponse(ZonedDateTime timestamp, Duration duration) {

    public static OccurrenceResponse from(Occurrence occurrence) {
        return new OccurrenceResponse(occurrence.timestamp(), occurrence.duration());
    }
}
