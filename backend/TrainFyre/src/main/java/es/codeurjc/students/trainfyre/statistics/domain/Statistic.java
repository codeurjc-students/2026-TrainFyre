package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.util.Objects;

/**
 * What happened to a target in a period. A statistic is only inserted: once it is stored it is never changed, which
 * is why it is a record.
 *
 * @param key     the target, the granularity and the period it is about
 * @param metrics what happened in that period
 * @throws NullPointerException if the key or the metrics are {@code null}
 */
@AggregateRoot
public record Statistic(@Identity StatisticKey key, IncidenceMetrics metrics) {

    public Statistic {
        Objects.requireNonNull(key, "key should not be null");
        Objects.requireNonNull(metrics, "metrics should not be null");
    }
}
