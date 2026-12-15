package es.codeurjc.students.trainfyre.network.application.port.in.command;

import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.util.Objects;

@Command
public record UpdateMapBoundsCommand(MapRef map, MapBounds bounds, Instant now) {

    public UpdateMapBoundsCommand {
        Objects.requireNonNull(map, "map should not be null");
        Objects.requireNonNull(bounds, "bounds should not be null");
        Objects.requireNonNull(now, "now should not be null");
    }
}
