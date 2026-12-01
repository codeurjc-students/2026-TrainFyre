package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * An alert subscription as it travels in a request.
 */
public record AlertSubscriptionRequest(
        @NotEmpty
        Set<@NotNull Long> lines,

        @NotNull
        ZonedDateTime startTime,

        @NotNull
        ZonedDateTime endTime,

        @NotEmpty
        Set<@NotNull DayOfWeek> daysOfTheWeek,

        @NotNull
        ZonedDateTime expiration
) {

    public AlertSubscription toDomain() {
        return new AlertSubscription(lines, startTime, endTime, EnumSet.copyOf(daysOfTheWeek), expiration);
    }
}
