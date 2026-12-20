package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * What a statistic is about: a whole map or one line of a map.
 */
@ValueObject
public sealed interface StatisticTarget permits MapTarget, LineTarget {
}
