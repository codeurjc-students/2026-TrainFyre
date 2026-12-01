package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.Set;

/**
 * An alert subscription as the API shows it.
 */
public record AlertSubscriptionResponse(
        Set<Long> lines,
        ZonedDateTime startTime,
        ZonedDateTime endTime,
        Set<DayOfWeek> daysOfTheWeek,
        ZonedDateTime expiration
) {

    public static AlertSubscriptionResponse from(AlertSubscription subscription) {
        return new AlertSubscriptionResponse(
                subscription.lines(),
                subscription.startTime(),
                subscription.endTime(),
                subscription.daysOfTheWeek(),
                subscription.expiration()
        );
    }
}
