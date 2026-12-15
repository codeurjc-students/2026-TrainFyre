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

    /**
     * The statistic of a period made of the statistics of the smaller periods inside it, such as a month made of
     * days. The children may leave gaps, because a day with no data or with no incidences is not stored; the
     * metrics of the parent are those of the children added together.
     *
     * @throws NullPointerException     if the parent key, the children or a child are {@code null}
     * @throws IllegalStateException    if the parent is a day, which is not built from other statistics
     * @throws IllegalArgumentException if there are no children, or a child is of another target, is not of the
     *                                  granularity the parent is built from, starts outside the parent period or
     *                                  is repeated
     */
    public static Statistic compact(StatisticKey parentKey, List<Statistic> children) {
        Objects.requireNonNull(parentKey, "parent key should not be null");
        Objects.requireNonNull(children, "children should not be null");

        Granularity childGranularity = parentKey.granularity().source();
        List<Statistic> checkedChildren = List.copyOf(children);
        if (checkedChildren.isEmpty()) {
            throw new IllegalArgumentException("there should be at least one child to compact");
        }

        Set<StatisticKey> childKeys = new HashSet<>();
        IncidenceMetrics merged = IncidenceMetrics.empty();
        for (Statistic child : checkedChildren) {
            requireChildOf(parentKey, childGranularity, child.key());
            if (!childKeys.add(child.key())) {
                throw new IllegalArgumentException("a child should not be repeated");
            }
            merged = merged.merge(child.metrics());
        }

        return new Statistic(parentKey, merged);
    }

    private static void requireChildOf(StatisticKey parentKey, Granularity childGranularity, StatisticKey childKey) {
        if (!childKey.target().equals(parentKey.target())) {
            throw new IllegalArgumentException("a child should have the target of the parent");
        }
        if (childKey.granularity() != childGranularity) {
            throw new IllegalArgumentException("a child should have the granularity the parent is built from");
        }
        LocalDate firstDay = parentKey.periodStart();
        LocalDate lastDay = parentKey.granularity().periodEnd(firstDay);
        if (childKey.periodStart().isBefore(firstDay) || childKey.periodStart().isAfter(lastDay)) {
            throw new IllegalArgumentException("a child should start inside the period of the parent");
        }
    }
}
