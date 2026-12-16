package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.jmolecules.architecture.cqrs.Command;

@Command
public record SynchronizeTrackedMapCommand(TrackedMap map) {
}
