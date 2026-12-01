package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;

/**
 * A new incidence as it travels in a request.
 */
public record CreateIncidenceRequest(
        AffectedNetworkRequest affectedNetwork,
        OccurrenceRequest occurrence,
        DescriptionRequest description,
        ClassificationRequest classification
) {

    public CreateIncidenceCommand toCommand() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
