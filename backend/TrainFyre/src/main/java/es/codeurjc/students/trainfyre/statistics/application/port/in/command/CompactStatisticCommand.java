package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

@Command
public record CompactStatisticCommand(StatisticKey parentKey) {

    public CompactStatisticCommand {
        Objects.requireNonNull(parentKey, "parent key should not be null");
    }
}
