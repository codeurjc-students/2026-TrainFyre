package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A stop of a {@link TransportMap}, identified inside it by the external id of the provider. The station, also by its
 * external id, is optional: a {@code null} or blank one means that the provider does not group its stops. The texts are
 * stripped.
 *
 * @throws NullPointerException if any value but {@code stationExternalId} is {@code null}
 * @throws IllegalArgumentException if {@code externalId} or {@code name} is empty or blank
 */
@ValueObject
public record Stop(String externalId, String stationExternalId, String name, GeoPoint location) {

    public Stop {
        externalId = requireText(externalId, "external id");
        stationExternalId = stationExternalId == null || stationExternalId.isBlank() ? null : stationExternalId.strip();
        name = requireText(name, "name");
        Objects.requireNonNull(location, "location should not be null");
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " should not be null");
        if (value.isBlank()) throw new IllegalArgumentException(name + " should not be empty or blank");

        return value.strip();
    }
}
