package es.codeurjc.students.trainfyre.common.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * When an incidence starts and how long it lasts. A {@code null} duration means zero, an instantaneous incidence.
 * The zone of the start is kept but does not matter when comparing: 12:37 in Madrid and 11:37 in UTC are the same
 * instant, and the storage or an administrator may write it in another zone. It starts and ends at a whole second: no
 * provider says more, and every storage gives back the same occurrence that it was given. When it is {@code openEnded} nobody has
 * said when it ends: the duration is only a calculation of this application, that moves while the incidence goes on.
 *
 * @throws IllegalArgumentException if the timestamp is {@code null} or the duration is negative
 */
@ValueObject
public record Occurrence(ZonedDateTime timestamp, Duration duration, boolean openEnded) {

    /** How long an instantaneous incidence is current. The web client has the same value. */
    public static final Duration INSTANT_WINDOW = Duration.ofHours(6);

    public Occurrence{
        if(timestamp == null) throw new IllegalArgumentException("timestamp should not be null");
        if(duration == null) duration = Duration.ZERO;
        if(duration.isNegative()) throw new IllegalArgumentException("duration should not be negative");
        // With the fraction of the start, so that the end is the same.
        duration = duration.plusNanos(timestamp.getNano()).truncatedTo(ChronoUnit.SECONDS);
        timestamp = timestamp.truncatedTo(ChronoUnit.SECONDS);
    }

    /** An occurrence whose end is known. */
    public Occurrence(ZonedDateTime timestamp, Duration duration) {
        this(timestamp, duration, false);
    }

    public boolean isInstantaneous() {
        return duration.isZero();
    }

    public ZonedDateTime endsAt() {
        return timestamp.plus(duration);
    }

    /**
     * Whether a rider should know about it at {@code now}: from its start, included, to its end, not included. An instantaneous one
     * would be over before anyone could read it, so it is shown during {@link #INSTANT_WINDOW}.
     */
    public boolean isCurrentAt(Instant now) {
        Instant start = timestamp.toInstant();
        Instant end = start.plus(isInstantaneous() ? INSTANT_WINDOW : duration);

        return !start.isAfter(now) && end.isAfter(now);
    }

    /** The same start with a known end. */
    public Occurrence endingAt(Instant end) {
        return new Occurrence(timestamp, Duration.between(timestamp.toInstant(), end));
    }

    /**
     * Whether it says the same as {@code other} to a rider: they are equal, or neither has a known end and they only
     * differ in the calculated one.
     */
    public boolean forecastsTheSameAs(Occurrence other) {
        return equals(other)
                || openEnded && other.openEnded && timestamp.toInstant().equals(other.timestamp.toInstant());
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Occurrence that
                && timestamp.toInstant().equals(that.timestamp.toInstant())
                && duration.equals(that.duration)
                && openEnded == that.openEnded;
    }

    @Override
    public int hashCode() {
        return Objects.hash(timestamp.toInstant(), duration, openEnded);
    }
}
