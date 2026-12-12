package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record MapBoundsRequest(
        @NotNull Double south,
        @NotNull Double west,
        @NotNull Double north,
        @NotNull Double east
) {

    public MapBounds toDomain() {
        throw new UnsupportedOperationException();
    }

    public UpdateMapBoundsCommand toCommand(MapRef map, Instant now) {
        throw new UnsupportedOperationException();
    }
}
