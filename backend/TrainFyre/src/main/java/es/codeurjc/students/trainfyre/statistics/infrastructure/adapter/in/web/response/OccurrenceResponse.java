package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;


import java.time.Duration;
import java.time.ZonedDateTime;

public record OccurrenceResponse(ZonedDateTime timestamp, Duration duration, boolean openEnded) {

    public static OccurrenceResponse from(Occurrence occurrence) {
        return new OccurrenceResponse(occurrence.timestamp(), occurrence.duration(), false);
    }
}
