package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

@AggregateRoot
public record Statistic (

        @Identity StatisticKey statisticKey,
        IncidenceMetrics incidenceMetrics

)

{ }
