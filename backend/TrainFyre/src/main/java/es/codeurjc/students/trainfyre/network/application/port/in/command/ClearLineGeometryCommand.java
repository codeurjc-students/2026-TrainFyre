package es.codeurjc.students.trainfyre.network.application.port.in.command;

import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;

@Command
public record ClearLineGeometryCommand(MapRef map, LineRef line, Instant now) {
}
