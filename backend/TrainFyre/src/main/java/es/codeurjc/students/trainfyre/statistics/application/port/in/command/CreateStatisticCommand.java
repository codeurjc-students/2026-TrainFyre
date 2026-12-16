package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * Asks for a statistic with already computed metrics to be stored, such as the one of a day.
 *
 * @param key     the target, the granularity and the period of the statistic
 * @param metrics what happened in that period
 * @throws NullPointerException if the key or the metrics are {@code null}
 */
@Command
public record CreateStatisticCommand(StatisticKey key, IncidenceMetrics metrics) {

    public CreateStatisticCommand {
        Objects.requireNonNull(key, "key should not be null");
        Objects.requireNonNull(metrics, "metrics should not be null");
    }
}
