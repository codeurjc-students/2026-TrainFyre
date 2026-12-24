package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Objects;

/**
 * When an incidence starts and how long it lasts. A {@code null} duration means zero, an instantaneous incidence.
 * The zone of the start is kept but does not matter when comparing: 12:37 in Madrid and 11:37 in UTC are the same
 * instant, and the storage or an administrator may write it in another zone.
 *
 * @throws IllegalArgumentException if the timestamp is {@code null} or the duration is negative
 */
@ValueObject
public record Occurrence(ZonedDateTime timestamp, Duration duration, boolean openEnded) {

    public Occurrence{
        if(timestamp == null) throw new IllegalArgumentException("timestamp should not be null");
        if(duration == null) duration = Duration.ZERO;
        if(duration.isNegative()) throw new IllegalArgumentException("duration should not be negative");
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

    @Override
    public boolean equals(Object other) {
        return other instanceof Occurrence that
                && timestamp.toInstant().equals(that.timestamp.toInstant())
                && duration.equals(that.duration);
    }

    @Override
    public int hashCode() {
        return Objects.hash(timestamp.toInstant(), duration);
    }
}
