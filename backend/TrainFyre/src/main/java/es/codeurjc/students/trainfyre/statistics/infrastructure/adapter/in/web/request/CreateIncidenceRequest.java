package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A new incidence as it travels in a request.
 */
public record CreateIncidenceRequest(
        @NotNull @Valid AffectedNetworkRequest affectedNetwork,
        @NotNull @Valid OccurrenceRequest occurrence,
        @NotNull @Valid DescriptionRequest description,
        @NotNull @Valid ClassificationRequest classification,
        @Size(max = IncidenceConstraints.TEXT_MAX_LENGTH) String externalId
) {

    /**
     * @throws IllegalArgumentException if any value is not valid for the domain
     */
    public CreateIncidenceCommand toCommand() {
        return new CreateIncidenceCommand(
                affectedNetwork.toDomain(),
                occurrence.toDomain(),
                description.toDomain(),
                classification.toDomain(),
                externalId
        );
    }
}
