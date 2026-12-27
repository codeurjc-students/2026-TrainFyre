package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A line on a service day, by the external ids of its provider.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if an id is blank
 */
@ValueObject
public record LineDay(String provider, String mapExternalId, String lineExternalId, LocalDate serviceDate) {

    public LineDay {
        requireText(provider, "provider");
        requireText(mapExternalId, "map external id");
        requireText(lineExternalId, "line external id");
        Objects.requireNonNull(serviceDate, "service date should not be null");
    }

    private static void requireText(String value, String name) {
        Objects.requireNonNull(value, name + " should not be null");
        if (value.isBlank()) throw new IllegalArgumentException(name + " should not be blank");
    }
}
