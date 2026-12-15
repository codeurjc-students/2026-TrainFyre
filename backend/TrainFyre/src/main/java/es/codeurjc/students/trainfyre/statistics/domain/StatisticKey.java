package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;

@ValueObject
record StatisticKey(StatisticTarget target, Granularity granularity, LocalDate periodStart) {
}
