package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;

import java.util.List;

public record AffectedNetworkResponse(String provider, String mapExternalId, List<String> lineExternalIds) {

    public static AffectedNetworkResponse from(AffectedNetwork network) {
        return new AffectedNetworkResponse(network.map().provider(), network.map().externalId(), network.lineExternalIds());
    }
}
