package es.codeurjc.students.trainfyre.network.application.port.in.command;

import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * The whole state of a map that a data provider reports: its metadata, whose source says which map it is, the
 * bounds that frame it, and its lines, which do not need an id and may have a geometry. If the map already
 * exists it takes this state, otherwise it is created. The lines are copied; none means the report carries no
 * lines. The bounds are optional: none means that the report does not know them, so the stored ones are kept.
 * So are the stops, which are also copied.
 *
 * @throws NullPointerException if {@code mapMetadata} or {@code now} is {@code null}, or any line or stop is
 */
@Command
public record UpsertTransportMapCommand(MapMetadata mapMetadata, MapBounds mapBounds, Collection<Line> lines, Collection<Stop> stops, Instant now) {

    public UpsertTransportMapCommand {
        Objects.requireNonNull(mapMetadata, "map metadata should not be null");
        Objects.requireNonNull(now, "now should not be null");
        lines = lines == null ? List.of() : List.copyOf(lines);
        stops = stops == null ? List.of() : List.copyOf(stops);
    }

    /** A report that does not know the stops of the map. */
    public UpsertTransportMapCommand(MapMetadata mapMetadata, MapBounds mapBounds, Collection<Line> lines, Instant now) {
        this(mapMetadata, mapBounds, lines, null, now);
    }

    /** A report that does not know the bounds nor the stops of the map. */
    public UpsertTransportMapCommand(MapMetadata mapMetadata, Collection<Line> lines, Instant now) {
        this(mapMetadata, null, lines, now);
    }
}
