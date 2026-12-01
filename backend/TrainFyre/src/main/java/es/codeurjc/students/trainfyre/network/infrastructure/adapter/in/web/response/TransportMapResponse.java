package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.TransportMap;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TransportMapResponse(
        UUID id,
        String provider,
        String externalId,
        String name,
        String timezone,
        String country,
        String website,
        Instant lastUpdatedAt,
        List<LineResponse> lines
) {

    public static TransportMapResponse from(TransportMap map) {
        throw new UnsupportedOperationException();
    }
}
