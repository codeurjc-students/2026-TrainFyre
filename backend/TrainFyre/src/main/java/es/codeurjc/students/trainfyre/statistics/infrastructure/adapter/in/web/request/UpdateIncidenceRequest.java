package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpdateIncidenceCommand;

import java.util.UUID;

/**
 * The changes to an incidence: only the groups that are present are changed.
 */
public record UpdateIncidenceRequest(
        AffectedNetworkRequest affectedNetwork,
        OccurrenceRequest occurrence,
        DescriptionRequest description,
        ClassificationRequest classification
) {

    public UpdateIncidenceCommand toCommand(UUID id) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
