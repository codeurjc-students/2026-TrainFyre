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

    private static final String DAY_REQUIRED = "any day should not be null";

    /**
     * The first day of the period of this granularity that contains the given day.
     *
     * @throws NullPointerException if the day is {@code null}
     */
    public LocalDate periodStart(LocalDate anyDay) {
        Objects.requireNonNull(anyDay, DAY_REQUIRED);

        return switch (this) {
            case DAY -> anyDay;
            case WEEK -> anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> anyDay.with(TemporalAdjusters.firstDayOfMonth());
            case YEAR -> anyDay.with(TemporalAdjusters.firstDayOfYear());
        };
    }

    /**
     * The last day, inclusive, of the period of this granularity that contains the given day.
     *
     * @throws NullPointerException if the day is {@code null}
     */
    public LocalDate periodEnd(LocalDate anyDay) {
        Objects.requireNonNull(anyDay, DAY_REQUIRED);

        return switch (this) {
            case DAY -> anyDay;
            case WEEK -> anyDay.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
            case MONTH -> anyDay.with(TemporalAdjusters.lastDayOfMonth());
            case YEAR -> anyDay.with(TemporalAdjusters.lastDayOfYear());
        };
    }

    /**
     * The first day of the last period of this granularity that is over on the given day, which is the most recent
     * one that can have a statistic: the day before, the week, month or year before the one the day belongs to.
     *
     * @throws NullPointerException if the day is {@code null}
     */
    public LocalDate lastPeriodOver(LocalDate today) {
        Objects.requireNonNull(today, DAY_REQUIRED);

        LocalDate start = periodStart(today.minusDays(1));

        return periodEnd(start).isBefore(today) ? start : periodStart(start.minusDays(1));
    }

    /**
     * The granularity the statistics of this one are built from: weeks and months from days, years from months.
     *
     * @throws IllegalStateException for {@link #DAY}, which is computed from incidences and not from other statistics
     */
    public Granularity source() {
        return switch (this) {
            case DAY -> throw new IllegalStateException("day statistics are not built from another granularity");
            case WEEK, MONTH -> DAY;
            case YEAR -> MONTH;
        };
    }
}
