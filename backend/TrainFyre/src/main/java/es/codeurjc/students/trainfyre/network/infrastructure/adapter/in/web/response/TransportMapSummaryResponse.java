package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;

import java.time.Instant;
import java.util.UUID;

public record TransportMapSummaryResponse(
        UUID id,
        String provider,
        String externalId,
        String name,
        String timezone,
        String country,
        String website,
        Instant lastUpdatedAt
) {

    public static TransportMapSummaryResponse from(TransportMap map) {
        throw new UnsupportedOperationException();
    }

    public static SliceResponse<TransportMapSummaryResponse> fromSlice(SliceResponse<TransportMap> slice) {
        throw new UnsupportedOperationException();
    }
}
