package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.Set;

/**
 * An alert subscription as it travels in a request.
 */
public record AlertSubscriptionRequest(
        Set<Long> lines,
        ZonedDateTime startTime,
        ZonedDateTime endTime,
        Set<DayOfWeek> daysOfTheWeek,
        ZonedDateTime expiration
) {

    public AlertSubscription toDomain() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
