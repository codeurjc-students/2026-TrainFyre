package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;
import java.util.UUID;

/**
 * Asks for a map of the network that no longer exists to stop having statistics generated.
 *
 * @param mapId the id that the network module gave the map
 * @throws NullPointerException if the map id is {@code null}
 */
@Command
public record RemoveTrackedMapCommand(UUID mapId) {

    public RemoveTrackedMapCommand {
        Objects.requireNonNull(mapId, "map id should not be null");
    }
}
