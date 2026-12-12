package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record LineGeometryRequest(
        @NotBlank String type,
        @NotNull List<?> coordinates
) {

    public LineGeometry toDomain() {
        throw new UnsupportedOperationException();
    }

    public UpdateLineCommand toCommand(MapRef map, LineRef line, Instant now) {
        throw new UnsupportedOperationException();
    }
}
