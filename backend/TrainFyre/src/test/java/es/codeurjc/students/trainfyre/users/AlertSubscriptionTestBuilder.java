package es.codeurjc.students.trainfyre.users;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;

/**
 * Builds an alert subscription for line 1, on Mondays from 08:00 to 10:00 in Madrid, until the end of 2026.
 */
public class AlertSubscriptionTestBuilder {

    private Set<Long> lines = Set.of(1L);
    private LocalTime startTime = LocalTime.of(8, 0);
    private LocalTime endTime = LocalTime.of(10, 0);
    private ZoneId zone = ZoneId.of("Europe/Madrid");
    private EnumSet<DayOfWeek> daysOfTheWeek = EnumSet.of(DayOfWeek.MONDAY);
    private Instant expiration = Instant.parse("2026-12-31T23:59:59Z");

    public static AlertSubscriptionTestBuilder anAlertSubscription() {
        return new AlertSubscriptionTestBuilder();
    }

    public AlertSubscriptionTestBuilder withLines(Long... lines) {
        this.lines = Set.of(lines);
        return this;
    }

    public AlertSubscriptionTestBuilder withWindow(LocalTime startTime, LocalTime endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
        return this;
    }

    public AlertSubscriptionTestBuilder withZone(ZoneId zone) {
        this.zone = zone;
        return this;
    }

    public AlertSubscriptionTestBuilder withDays(DayOfWeek first, DayOfWeek... rest) {
        this.daysOfTheWeek = EnumSet.of(first, rest);
        return this;
    }

    public AlertSubscriptionTestBuilder withExpiration(Instant expiration) {
        this.expiration = expiration;
        return this;
    }

    public AlertSubscription build() {
        return new AlertSubscription(lines, startTime, endTime, zone, daysOfTheWeek, expiration);
    }
}
