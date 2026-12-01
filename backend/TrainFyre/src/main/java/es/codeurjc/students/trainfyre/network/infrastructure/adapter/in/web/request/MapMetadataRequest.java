package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.MapMetadata;

public record MapMetadataRequest(
        String provider,
        String externalId,
        String name,
        String timezone,
        String country,
        String website
) {

    public MapMetadata toDomain() {
        throw new UnsupportedOperationException();
    }
}
