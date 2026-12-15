package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.util.Objects;

@AggregateRoot
public record Statistic (

        @Identity StatisticKey key,
        IncidenceMetrics metrics

)

{
    public Statistic {
        Objects.requireNonNull(key, "key should not be null");
        Objects.requireNonNull(metrics, "metrics should not be null");
    }
}
