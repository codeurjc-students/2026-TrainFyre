package es.codeurjc.students.trainfyre.network.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

/**
 * Asks for every map to be announced to the rest of the system, as if all of them had just changed.
 */
@Command
public record AnnounceAllMapsCommand() {
}
