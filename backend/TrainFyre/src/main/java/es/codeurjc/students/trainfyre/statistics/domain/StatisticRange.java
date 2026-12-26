package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;
import java.util.Objects;

/**
 * The days that a map has statistics of, from the first to the last one, both included.
 *
 * @throws NullPointerException     if a day is {@code null}
 * @throws IllegalArgumentException if the first day is after the last one
 */
@ValueObject
public record StatisticRange(LocalDate firstDay, LocalDate lastDay) {

    public StatisticRange {
        Objects.requireNonNull(firstDay, "first day should not be null");
        Objects.requireNonNull(lastDay, "last day should not be null");
        if (firstDay.isAfter(lastDay)) throw new IllegalArgumentException("first day should not be after last day");
    }
}
