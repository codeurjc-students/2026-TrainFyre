package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.ZonedDateTime;

/**
 * When an incidence starts and how long it lasts. A {@code null} duration means zero, an instantaneous incidence.
 *
 * @throws IllegalArgumentException if the timestamp is {@code null} or the duration is negative
 */
@ValueObject
public record Occurrence(ZonedDateTime timestamp, Duration duration) {

    public Occurrence{
        if(timestamp == null) throw new IllegalArgumentException("timestamp should not be null");
        if(duration == null) duration = Duration.ZERO;
        if(duration.isNegative()) throw new IllegalArgumentException("duration should not be negative");
    }

    public boolean isInstantaneous() {
        return duration.isZero();
    }

    public ZonedDateTime endsAt() {
        return timestamp.plus(duration);
    }
}
