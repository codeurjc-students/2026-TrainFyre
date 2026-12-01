package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.LineType;

import java.time.Instant;

public record UpdateLineRequest(LineNameRequest name, LineType type, LineColorsRequest colors) {

    public UpdateLineCommand toCommand(MapRef map, LineRef line, Instant now) {
        throw new UnsupportedOperationException();
    }
}
