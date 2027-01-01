package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * The map and lines an incidence affects, as they travel in a request.
 */
public record AffectedNetworkRequest(
        @NotBlank
        @Size(max = IncidenceConstraints.TEXT_MAX_LENGTH)
        String provider,

        @NotBlank
        @Size(max = IncidenceConstraints.TEXT_MAX_LENGTH)
        String mapExternalId,

        @NotEmpty
        List<@NotBlank @Size(max = IncidenceConstraints.TEXT_MAX_LENGTH) String> lineExternalIds
) {

    /**
     * @throws IllegalArgumentException if the domain rejects the data, e.g. duplicated lines
     */
    public AffectedNetwork toDomain() {
        return new AffectedNetwork(new DataSource(provider, mapExternalId), lineExternalIds);
    }
}
