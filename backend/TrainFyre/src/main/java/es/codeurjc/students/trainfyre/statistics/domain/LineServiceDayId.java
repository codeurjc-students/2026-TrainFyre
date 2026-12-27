package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A line on a service day, by the external ids of its provider, like the incidences.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record LineServiceDayId(String provider, String mapExternalId, String lineExternalId, LocalDate serviceDate) {

    public LineServiceDayId {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(mapExternalId, "map external id should not be null");
        Objects.requireNonNull(lineExternalId, "line external id should not be null");
        Objects.requireNonNull(serviceDate, "service date should not be null");
    }
}
