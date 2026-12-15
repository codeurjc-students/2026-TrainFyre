package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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

    /** The statistic of a period made of the statistics of the smaller periods inside it. */
    public static Statistic compact(StatisticKey parentKey, List<Statistic> children) {
        Objects.requireNonNull(parentKey, "parent key should not be null");
        Objects.requireNonNull(children, "children should not be null");

        Granularity sourceGranularity = parentKey.granularity().source();
        List<Statistic> checkedChildren = List.copyOf(children);
        if (checkedChildren.isEmpty()) throw new IllegalArgumentException("there should be at least one child to compact");

        LocalDate lastDay = parentKey.granularity().periodEnd(parentKey.periodStart());
        Set<StatisticKey> keys = new HashSet<>();
        IncidenceMetrics merged = IncidenceMetrics.empty();
        for (Statistic child : checkedChildren) {
            requireChildOf(parentKey, sourceGranularity, lastDay, child.key());
            if (!keys.add(child.key())) throw new IllegalArgumentException("a child should not be repeated");
            merged = merged.merge(child.metrics());
        }

        return new Statistic(parentKey, merged);
    }

    private static void requireChildOf(StatisticKey parentKey, Granularity sourceGranularity, LocalDate lastDay, StatisticKey childKey) {
        if (!childKey.target().equals(parentKey.target())) throw new IllegalArgumentException("a child should have the target of the parent");
        if (childKey.granularity() != sourceGranularity) throw new IllegalArgumentException("a child should have the granularity the parent is built from");
        if (childKey.periodStart().isBefore(parentKey.periodStart()) || childKey.periodStart().isAfter(lastDay)) {
            throw new IllegalArgumentException("a child should start inside the period of the parent");
        }
    }
}
