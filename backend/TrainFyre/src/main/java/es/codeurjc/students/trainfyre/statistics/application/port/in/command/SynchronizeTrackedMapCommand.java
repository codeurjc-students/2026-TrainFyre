package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * Asks for what statistics know about a map of the network to match the given map, which replaces the one they have.
 *
 * @param map the map as the network module describes it now
 * @throws NullPointerException if the map is {@code null}
 */
@Command
public record SynchronizeTrackedMapCommand(TrackedMap map) {

    public SynchronizeTrackedMapCommand {
        Objects.requireNonNull(map, "map should not be null");
    }
}
