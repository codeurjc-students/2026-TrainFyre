package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.ZonedDateTime;

/**
 * When an incidence starts and how long it lasts. A {@code null} duration means zero, an instantaneous incidence.
 * When it is {@code openEnded} the provider has not said when it ends, so the duration is only a calculation that
 * moves while the incidence goes on.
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
}
