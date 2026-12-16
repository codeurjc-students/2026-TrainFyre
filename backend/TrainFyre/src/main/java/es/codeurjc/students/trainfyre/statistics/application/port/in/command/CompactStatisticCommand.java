package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * Asks for the statistic of a period to be built from the statistics of the smaller periods inside it.
 *
 * @param parentKey the target, the granularity and the period to build, such as a month made of days
 * @throws NullPointerException if the parent key is {@code null}
 */
@Command
public record CompactStatisticCommand(StatisticKey parentKey) {

    public CompactStatisticCommand {
        Objects.requireNonNull(parentKey, "parent key should not be null");
    }
}
