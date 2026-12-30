package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A stop of a reported map, identified inside it by the external id of the provider. The station, also by its external id,
 * is optional: a {@code null} or blank one means that the provider does not group its stops. The texts are stripped.
 *
 * @throws NullPointerException if any value but {@code stationExternalId} is {@code null}
 * @throws IllegalArgumentException if {@code externalId} or {@code name} is empty or blank
 */
@ValueObject
public record ReportedStop(String externalId, String stationExternalId, String name, GeoPoint location) {

    public ReportedStop {
        externalId = ExternalId.of(externalId, "external id");
        stationExternalId = stationExternalId == null || stationExternalId.isBlank() ? null : stationExternalId.strip();
        name = Objects.requireNonNull(name, "name should not be null").strip();
        if (name.isEmpty()) throw new IllegalArgumentException("name should not be empty or blank");
        Objects.requireNonNull(location, "location should not be null");
    }
}
