package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceDetails;

import java.util.UUID;

/**
 * An incidence as the API shows it, in a page or on its own.
 */
public record IncidenceResponse(
        UUID id,
        AffectedNetworkResponse affectedNetwork,
        OccurrenceResponse occurrence,
        DescriptionResponse description,
        ClassificationResponse classification
) {

    public static IncidenceResponse from(Incidence incidence) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static IncidenceResponse from(UUID id, IncidenceDetails details) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static PagedResponse<IncidenceResponse> fromPage(PagedResponse<Incidence> page) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
