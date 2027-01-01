package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Objects;

/**
 * How many trips had a delay, and the sum of their delays, where one that was early counts as zero.
 *
 * @throws NullPointerException if the total is {@code null}
 * @throws IllegalArgumentException if the trips are negative
 */
@ValueObject
public record DelayTotal(int trips, Duration total) {

    static final DelayTotal NONE = new DelayTotal(0, Duration.ZERO);

    public DelayTotal {
        Objects.requireNonNull(total, "total should not be null");
        if (trips < 0) throw new IllegalArgumentException("trips should not be negative");
    }

    /** The one of a single trip. */
    static DelayTotal of(Duration delay) {
        throw new UnsupportedOperationException();
    }

    DelayTotal plus(DelayTotal other) {
        throw new UnsupportedOperationException();
    }
}
