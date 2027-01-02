package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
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

    public static final int MAX_LINES = 400;

    public AlertSubscription {
        Objects.requireNonNull(lines, "lines should not be null");
        Objects.requireNonNull(startTime, "startTime should not be null");
        Objects.requireNonNull(endTime, "endTime should not be null");
        Objects.requireNonNull(zone, "zone should not be null");
        Objects.requireNonNull(daysOfTheWeek, "daysOfTheWeek should not be null");
        Objects.requireNonNull(expiration, "expiration should not be null");

        if (lines.isEmpty()) throw new IllegalArgumentException("lines should not be empty");
        if (daysOfTheWeek.isEmpty()) throw new IllegalArgumentException("daysOfTheWeek should not be empty");
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("the window should end after it starts, on the same day");
        }
        if (zone instanceof ZoneOffset) {
            throw new IllegalArgumentException("zone should be a region, such as Europe/Madrid, not an offset");
        }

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
        Objects.requireNonNull(lineIds, "lineIds should not be null");
        Objects.requireNonNull(start, "start should not be null");
        Objects.requireNonNull(end, "end should not be null");
        Objects.requireNonNull(now, "now should not be null");
        if (end.isBefore(start)) throw new IllegalArgumentException("end should not be before start");

        if (lineIds.stream().noneMatch(lines::contains)) return false;

        // Only the part of the incidence that has not finished yet and is not after the expiration matters.
        Instant from = start.isAfter(now) ? start : now;
        Instant to = end.isBefore(expiration) ? end : expiration;
        return !from.isAfter(to) && overlapsAWindow(from, to);
    }

    private boolean overlapsAWindow(Instant from, Instant to) {
        LocalDate lastDay = to.atZone(zone).toLocalDate();
        for (LocalDate day = from.atZone(zone).toLocalDate(); !day.isAfter(lastDay); day = day.plusDays(1)) {
            if (daysOfTheWeek.contains(day.getDayOfWeek()) && windowOverlaps(day, from, to)) return true;
        }
        return false;
    }

    private boolean windowOverlaps(LocalDate day, Instant from, Instant to) {
        Instant windowStart = day.atTime(startTime).atZone(zone).toInstant();
        Instant windowEnd = day.atTime(endTime).atZone(zone).toInstant();
        return !windowStart.isAfter(to) && !windowEnd.isBefore(from);
    }
}
