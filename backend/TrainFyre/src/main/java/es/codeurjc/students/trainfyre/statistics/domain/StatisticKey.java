package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;
import java.util.Objects;

/**
 * The composite key of a statistic: what it is about, the size of its period and the period itself. Any day of the
 * period can be given; the key keeps the first day of that period, so two days of the same period give equal keys.
 *
 * @throws NullPointerException if the target, the granularity or the period start is {@code null}
 */
@ValueObject
public record StatisticKey(StatisticTarget target, Granularity granularity, LocalDate periodStart) {

    public StatisticKey {
        Objects.requireNonNull(target, "target should not be null");
        Objects.requireNonNull(granularity, "granularity should not be null");
        Objects.requireNonNull(periodStart, "period start should not be null");

        periodStart = granularity.periodStart(periodStart);
    }

    /** The last day of its period that is over, which is before the period if none is. */
    public LocalDate lastDayOver(LocalDate today) {
        LocalDate yesterday = today.minusDays(1);
        LocalDate lastDay = granularity.periodEnd(periodStart);

        return lastDay.isBefore(yesterday) ? lastDay : yesterday;
    }
}
