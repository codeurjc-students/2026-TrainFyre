package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import java.time.Duration;
import java.time.ZonedDateTime;

/**
 * When an incidence starts and how long it lasts, as the API shows it. When it is {@code openEnded} nobody has said when
 * it ends: the duration is only a calculation that moves while the incidence goes on, and should not be shown as its end.
 */
public record OccurrenceResponse(ZonedDateTime timestamp, Duration duration, boolean openEnded) {

    public static OccurrenceResponse from(Occurrence occurrence) {
        return new OccurrenceResponse(occurrence.timestamp(), occurrence.duration(), occurrence.openEnded());
    }
}
