package es.codeurjc.students.trainfyre.network.application.port.in.command;

import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;

@Command
public record UpdateMapBoundsCommand(MapRef map, MapBounds bounds, Instant now) {
}
