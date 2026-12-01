package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpdateIncidenceCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * The changes to an incidence: only the groups that are present are changed.
 */
public record UpdateIncidenceRequest(
        @Valid AffectedNetworkRequest affectedNetwork,
        @Valid OccurrenceRequest occurrence,
        @Valid DescriptionRequest description,
        @Valid ClassificationRequest classification
) {

    @JsonIgnore
    @AssertTrue(message = "At least one modification must be provided")
    public boolean isModifying() {
        return affectedNetwork != null || occurrence != null || description != null || classification != null;
    }

    /**
     * @throws IllegalArgumentException if any value is not valid for the domain
     */
    public UpdateIncidenceCommand toCommand(UUID id) {
        return new UpdateIncidenceCommand(
                id,
                convert(affectedNetwork, AffectedNetworkRequest::toDomain),
                convert(occurrence, OccurrenceRequest::toDomain),
                convert(description, DescriptionRequest::toDomain),
                convert(classification, ClassificationRequest::toDomain)
        );
    }

    private static <T, R> R convert(T group, Function<T, R> toDomain) {
        return Optional.ofNullable(group).map(toDomain).orElse(null);
    }
}
