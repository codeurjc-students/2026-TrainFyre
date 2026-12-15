package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;

import java.time.LocalDate;

@AggregateRoot
public enum Granularity { DAY, WEEK, MONTH, YEAR;

    LocalDate periodStart(LocalDate anyDay) {
        return null;
    }

}
