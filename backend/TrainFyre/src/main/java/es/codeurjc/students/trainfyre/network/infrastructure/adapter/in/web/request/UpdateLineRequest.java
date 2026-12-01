package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.LineChanges;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;

import java.time.Instant;

/**
 * Changes to a line as they travel in a request. A missing component is left as it was, and a given
 * {@code name} or {@code colors} replaces the whole one, so a client that wants to change only one of the
 * two names sends both.
 */
public record UpdateLineRequest(
        @Valid
        LineNameRequest name,

        LineType type,

        @Valid
        LineColorsRequest colors
) {

    @JsonIgnore
    @AssertTrue(message = "At least one change must be provided")
    public boolean isModifying() {
        return name != null || type != null || colors != null;
    }

    /**
     * @throws IllegalArgumentException if the name or colors are not valid for the domain
     */
    public UpdateLineCommand toCommand(MapRef map, LineRef line, Instant now) {
        LineName newName = name != null ? name.toDomain() : null;
        LineColors newColors = colors != null ? colors.toDomain() : null;

        return new UpdateLineCommand(map, line, new LineChanges(newName, type, newColors), now);
    }
}
