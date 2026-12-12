package es.codeurjc.students.trainfyre.network.application.port.in.command;

import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.util.Objects;

@Command
public record ClearMapBoundsCommand(MapRef map, Instant now) {

    public ClearMapBoundsCommand {
        Objects.requireNonNull(map, "map should not be null");
        Objects.requireNonNull(now, "now should not be null");
    }
}
