package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;

import java.time.Instant;
import java.util.UUID;

/**
 * A map without its lines, as the API shows it in a slice. It never exposes the persistence version.
 */
public record TransportMapSummaryResponse(
        UUID id,
        String provider,
        String externalId,
        String name,
        String timezone,
        String country,
        String website,
        MapBoundsResponse bounds,
        Instant lastUpdatedAt
) {

    public static TransportMapSummaryResponse from(TransportMap map) {
        MapMetadata metadata = map.getMapMetadata();

        return new TransportMapSummaryResponse(
                map.getId().value(),
                metadata.source().provider(),
                metadata.source().externalId(),
                metadata.name(),
                metadata.timezone().getId(),
                metadata.country(),
                metadata.website() != null ? metadata.website().toString() : null,
                MapBoundsResponse.ofNullable(map.getMapBounds()),
                map.getLastUpdatedAt()
        );
    }

    public static SliceResponse<TransportMapSummaryResponse> fromSlice(SliceResponse<TransportMap> slice) {
        return new SliceResponse<>(
                slice.content().stream().map(TransportMapSummaryResponse::from).toList(),
                slice.page(),
                slice.hasNext()
        );
    }
}
