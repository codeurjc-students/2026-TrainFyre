package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;
import java.util.Objects;

@ValueObject
record StatisticKey(StatisticTarget target, Granularity granularity, LocalDate periodStart) {


    public StatisticKey {
        Objects.requireNonNull(target, "target should not be null");
        Objects.requireNonNull(granularity, "granularity should not be null");
        Objects.requireNonNull(periodStart, "periodStart should not be null");

        periodStart = granularity.periodStart(periodStart);
    }
}
