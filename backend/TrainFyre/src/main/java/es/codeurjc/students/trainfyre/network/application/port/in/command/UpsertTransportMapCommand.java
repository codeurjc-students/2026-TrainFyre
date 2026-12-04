package es.codeurjc.students.trainfyre.network.application.port.in.command;

import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * The whole state of a map that a data provider reports: its metadata, whose source says which map it is, and
 * its lines, which do not need an id. If the map already exists it takes this state, otherwise it is created.
 * The lines are copied; none means the report carries no lines.
 *
 * @throws NullPointerException if {@code mapMetadata} or {@code now} is {@code null}, or any line is
 */
@Command
public record UpsertTransportMapCommand(MapMetadata mapMetadata, Collection<Line> lines, Instant now) {

    public UpsertTransportMapCommand {
        Objects.requireNonNull(mapMetadata, "map metadata should not be null");
        Objects.requireNonNull(now, "now should not be null");
        lines = lines == null ? List.of() : List.copyOf(lines);
    }
}
