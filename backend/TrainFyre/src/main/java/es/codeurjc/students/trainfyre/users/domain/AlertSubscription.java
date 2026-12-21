package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * The lines a user wants to hear about and when: a daily time window, from {@code startTime} to
 * {@code endTime} in the time zone {@code zone}, on the given days of the week, until {@code expiration}.
 * The collections are copied, so changing the ones given afterwards does not change the value.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record AlertSubscription(Set<Long> lines, LocalTime startTime, LocalTime endTime, ZoneId zone,
                                EnumSet<DayOfWeek> daysOfTheWeek, Instant expiration) {

    public AlertSubscription {
        Objects.requireNonNull(lines, "lines should not be null");
        Objects.requireNonNull(startTime, "startTime should not be null");
        Objects.requireNonNull(endTime, "endTime should not be null");
        Objects.requireNonNull(zone, "zone should not be null");
        Objects.requireNonNull(daysOfTheWeek, "daysOfTheWeek should not be null");
        Objects.requireNonNull(expiration, "expiration should not be null");

        lines = Set.copyOf(lines);
        daysOfTheWeek = daysOfTheWeek.clone();
    }

    @Override
    public EnumSet<DayOfWeek> daysOfTheWeek() {
        return daysOfTheWeek.clone();
    }
}
