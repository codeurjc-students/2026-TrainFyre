package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Objects;

/**
 * The size of the periods statistics are grouped by. A week starts on Monday.
 */
@ValueObject
public enum Granularity {
    DAY,
    WEEK,
    MONTH,
    YEAR;

    /**
     * The first day of the period of this granularity that contains the given day.
     *
     * @throws NullPointerException if the day is {@code null}
     */
    LocalDate periodStart(LocalDate anyDay) {
        Objects.requireNonNull(anyDay, "any day should not be null");

        return switch (this) {
            case DAY -> anyDay;
            case WEEK -> anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> anyDay.with(TemporalAdjusters.firstDayOfMonth());
            case YEAR -> anyDay.with(TemporalAdjusters.firstDayOfYear());
        };
    }

    LocalDate periodEnd(LocalDate anyDay) {
        Objects.requireNonNull(anyDay, "any day should not be null");

        return switch (this) {
            case DAY -> anyDay;
            case WEEK -> anyDay.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
            case MONTH -> anyDay.with(TemporalAdjusters.lastDayOfMonth());
            case YEAR -> anyDay.with(TemporalAdjusters.lastDayOfYear());
        };
    }
}
