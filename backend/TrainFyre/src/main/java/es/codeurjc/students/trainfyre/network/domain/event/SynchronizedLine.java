package es.codeurjc.students.trainfyre.network.domain.event;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A line of a synchronized map: the id that the network module gave it and the external id that the provider uses.
 *
 * @throws NullPointerException if the line id or the external id is {@code null}
 * @throws IllegalArgumentException if the external id is blank
 */
@ValueObject
public record SynchronizedLine(Long lineId, String externalId, String code) {

    public SynchronizedLine {
        Objects.requireNonNull(lineId, "line id should not be null");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
    }
}
