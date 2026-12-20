package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.util.Objects;

/**
 * Asks for the statistics that are due at a moment to be generated.
 *
 * @param now the moment the cycle runs at, which decides which days and periods are over
 * @throws NullPointerException if now is {@code null}
 */
@Command
public record RunStatisticsCycleCommand(Instant now) {

    public RunStatisticsCycleCommand {
        Objects.requireNonNull(now, "now should not be null");
    }
}
