package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.trips.domain.event.DelaySource;
import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * How late a trip is now.
 *
 * @param delay negative if it is early
 * @param seenAt when its vehicle was seen for the last time
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record LiveDelay(Duration delay, DelaySource source, Instant seenAt) {

    public LiveDelay {
        Objects.requireNonNull(delay, "delay should not be null");
        Objects.requireNonNull(source, "source should not be null");
        Objects.requireNonNull(seenAt, "seenAt should not be null");
    }
}
