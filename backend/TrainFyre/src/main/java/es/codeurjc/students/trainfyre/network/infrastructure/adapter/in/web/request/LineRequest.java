package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * A new line as it travels in a request, either alone or inside the request that creates a map. If the colors
 * are missing the line gets default ones.
 */
public record LineRequest(
        @NotBlank
        @Size(max = NetworkConstraints.IDENTIFIER_MAX_LENGTH)
        @Pattern(regexp = NetworkConstraints.IDENTIFIER_PATTERN)
        String externalId,

        @NotNull
        @Valid
        LineNameRequest name,

        @NotNull
        LineType type,

        @Valid
        LineColorsRequest colors
) {

    /**
     * Builds the line without id, as it is before being persisted.
     *
     * @throws IllegalArgumentException if the external id or the name or colors are not valid for the domain
     */
    public Line toLine() {
        return Line.createLine(externalId, name.toDomain(), type, colorsOrNull());
    }

    /**
     * @throws IllegalArgumentException if the external id or the name or colors are not valid for the domain
     */
    public CreateLineCommand toCommand(MapRef map, Instant now) {
        return new CreateLineCommand(map, externalId, name.toDomain(), type, colorsOrNull(), now);
    }

    private LineColors colorsOrNull() {
        return colors != null ? colors.toDomain() : null;
    }
}
