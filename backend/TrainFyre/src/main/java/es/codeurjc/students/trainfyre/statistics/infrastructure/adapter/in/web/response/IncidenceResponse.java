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
        ClassificationResponse classification,
        String externalId
) {

    public static IncidenceResponse from(Incidence incidence) {
        return from(incidence.getId(), incidence.getIncidenceDetails());
    }

    public static IncidenceResponse from(UUID id, IncidenceDetails details) {
        return new IncidenceResponse(
                id,
                AffectedNetworkResponse.from(details.affectedNetwork()),
                OccurrenceResponse.from(details.occurrence()),
                DescriptionResponse.from(details.description()),
                ClassificationResponse.from(details.classification()),
                details.externalId()
        );
    }

    public static PagedResponse<IncidenceResponse> fromPage(PagedResponse<Incidence> page) {
        return new PagedResponse<>(
                page.content().stream().map(IncidenceResponse::from).toList(),
                page.page(),
                page.size(),
                page.totalElements()
        );
    }
}
