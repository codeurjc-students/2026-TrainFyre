package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Objects;

@AggregateRoot
public enum Granularity { DAY, WEEK, MONTH, YEAR;

    LocalDate periodStart(LocalDate anyDay) {
        
        Objects.requireNonNull(anyDay, "any day should not be null");
        
        return switch (this) {
            case DAY -> anyDay;
            case WEEK -> anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> anyDay.with(TemporalAdjusters.firstDayOfMonth());
            case YEAR -> anyDay.with(TemporalAdjusters.firstDayOfYear());
        };
        
    }

}
