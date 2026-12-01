package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateTransportMapCommand;

import java.time.Instant;
import java.util.List;

public record CreateTransportMapRequest(MapMetadataRequest metadata, List<LineRequest> lines) {

    public CreateTransportMapCommand toCommand(Instant now) {
        throw new UnsupportedOperationException();
    }
}
