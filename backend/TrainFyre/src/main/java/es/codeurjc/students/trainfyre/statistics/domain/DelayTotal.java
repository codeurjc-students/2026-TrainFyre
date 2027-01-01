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


    public DelayTotal {
        Objects.requireNonNull(total, "total should not be null");
        if (trips < 0) throw new IllegalArgumentException("trips should not be negative");
    }

    /** The one of a single trip. */
    static DelayTotal of(Duration delay) {
        return new DelayTotal(1, delay.isPositive() ? delay : Duration.ZERO);
    }

    DelayTotal plus(DelayTotal other) {
        return new DelayTotal(trips + other.trips, total.plus(other.total));
    }
}
