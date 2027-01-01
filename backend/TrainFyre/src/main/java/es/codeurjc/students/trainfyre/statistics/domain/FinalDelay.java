package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Objects;

/**
 * How late a trip was at the end.
 *
 * @param delay negative if it was early
 * @param forecast whether it is the last one that the provider expected, because nobody saw the arrival
 * @throws NullPointerException if the delay is {@code null}
 */
@ValueObject
public record FinalDelay(Duration delay, boolean forecast) {

    public FinalDelay {
        Objects.requireNonNull(delay, "delay should not be null");
    }
}
