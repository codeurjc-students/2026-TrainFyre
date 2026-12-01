package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateTransportMapCommand;
import es.codeurjc.students.trainfyre.network.domain.Line;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

/**
 * A new map as it travels in a request: its metadata and, optionally, its lines.
 */
public record CreateTransportMapRequest(
        @NotNull
        @Valid
        MapMetadataRequest metadata,

        List<@NotNull @Valid LineRequest> lines
) {

    /**
     * @throws java.time.DateTimeException if the timezone is not a known zone
     * @throws IllegalArgumentException if any value is not valid for the domain
     */
    public CreateTransportMapCommand toCommand(Instant now) {
        List<Line> newLines = lines == null ? List.of() : lines.stream().map(LineRequest::toLine).toList();

        return new CreateTransportMapCommand(metadata.toDomain(), newLines, now);
    }
}
