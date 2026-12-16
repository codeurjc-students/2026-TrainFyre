package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;

@Command
public record RunStatisticsCycleCommand(Instant now) {
}
