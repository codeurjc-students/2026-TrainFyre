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
 * The window never crosses midnight and the zone is a region such as {@code Europe/Madrid}, so the window
 * follows its daylight saving changes. The collections are copied, so changing the ones given afterwards
 * does not change the value.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if there are no lines or days, the window does not end after it starts,
 *                                  or the zone is a fixed offset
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

    /**
     * Whether an incidence on {@code lineIds}, from {@code start} to {@code end}, concerns this subscription
     * at {@code now}: it shares a line and overlaps a window of a subscribed day, before {@code expiration},
     * and that overlap has not finished yet.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if {@code end} is before {@code start}
     */
    public boolean isAffectedBy(Set<Long> lineIds, Instant start, Instant end, Instant now) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
