package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineType;

import java.time.Instant;

public record LineRequest(String externalId, LineNameRequest name, LineType type, LineColorsRequest colors) {

    public Line toLine() {
        throw new UnsupportedOperationException();
    }

    public CreateLineCommand toCommand(MapRef map, Instant now) {
        throw new UnsupportedOperationException();
    }
}
