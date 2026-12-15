package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/**
 * The rectangle that frames a map as it travels in a request, with each edge named so the order of the corners
 * cannot be mixed up. All four are required; that they are valid degrees and frame an area is left to the domain.
 */
public record MapBoundsRequest(
        @NotNull Double south,
        @NotNull Double west,
        @NotNull Double north,
        @NotNull Double east
) {

    /**
     * @throws IllegalArgumentException if an edge is out of range or the south-west corner is past the north-east one
     */
    public MapBounds toDomain() {
        return new MapBounds(new GeoPoint(south, west), new GeoPoint(north, east));
    }

    /**
     * @throws IllegalArgumentException if the bounds are not valid for the domain
     */
    public UpdateMapBoundsCommand toCommand(MapRef map, Instant now) {
        return new UpdateMapBoundsCommand(map, toDomain(), now);
    }
}
