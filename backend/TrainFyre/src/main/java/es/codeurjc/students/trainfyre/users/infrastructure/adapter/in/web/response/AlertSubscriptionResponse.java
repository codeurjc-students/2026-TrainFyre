package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;

/**
 * An alert subscription as the API shows it.
 */
public record AlertSubscriptionResponse(
        Set<Long> lines,
        LocalTime startTime,
        LocalTime endTime,
        ZoneId zone,
        Set<DayOfWeek> daysOfTheWeek,
        Instant expiration
) {

    public static AlertSubscriptionResponse from(AlertSubscription subscription) {
        return new AlertSubscriptionResponse(
                subscription.lines(),
                subscription.startTime(),
                subscription.endTime(),
                subscription.zone(),
                subscription.daysOfTheWeek(),
                subscription.expiration()
        );
    }
}
