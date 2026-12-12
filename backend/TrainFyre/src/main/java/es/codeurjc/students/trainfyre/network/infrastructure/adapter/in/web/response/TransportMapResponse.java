package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.TransportMap;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A map with its lines, as the API shows it. It never exposes the persistence version.
 */
public record TransportMapResponse(
        UUID id,
        String provider,
        String externalId,
        String name,
        String timezone,
        String country,
        String website,
        MapBoundsResponse bounds,
        Instant lastUpdatedAt,
        List<LineResponse> lines
) {

    public static TransportMapResponse from(TransportMap map) {
        TransportMapSummaryResponse summary = TransportMapSummaryResponse.from(map);

        return new TransportMapResponse(
                summary.id(),
                summary.provider(),
                summary.externalId(),
                summary.name(),
                summary.timezone(),
                summary.country(),
                summary.website(),
                summary.bounds(),
                summary.lastUpdatedAt(),
                LineResponse.fromAll(map.lines())
        );
    }
}
