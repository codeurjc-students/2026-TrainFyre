package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;

import java.util.List;

/**
 * The map and lines an incidence affects, as they travel in a request.
 */
public record AffectedNetworkRequest(String provider, String mapExternalId, List<String> lineExternalIds) {

    public AffectedNetwork toDomain() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
