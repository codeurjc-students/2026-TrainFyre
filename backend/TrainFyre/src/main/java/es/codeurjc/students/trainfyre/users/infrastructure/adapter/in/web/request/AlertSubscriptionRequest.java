package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;

/**
 * An alert subscription as it travels in a request: a daily window ({@code "08:00"} to {@code "10:00"}) in a
 * time zone such as {@code "Europe/Madrid"}, on some days of the week, until an instant.
 */
public record AlertSubscriptionRequest(
        @NotEmpty
        @Size(max = AlertSubscription.MAX_LINES)
        Set<@NotNull Long> lines,

        @NotNull
        LocalTime startTime,

        @NotNull
        LocalTime endTime,

        @NotNull
        ZoneId zone,

        @NotEmpty
        Set<@NotNull DayOfWeek> daysOfTheWeek,

        @NotNull
        Instant expiration
) {

    public AlertSubscription toDomain() {
        return new AlertSubscription(lines, startTime, endTime, zone, EnumSet.copyOf(daysOfTheWeek), expiration);
    }
}
