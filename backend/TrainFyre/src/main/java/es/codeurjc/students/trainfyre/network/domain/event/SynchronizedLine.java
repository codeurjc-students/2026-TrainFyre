package es.codeurjc.students.trainfyre.network.domain.event;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A line of a synchronized map: the id that the network module gave it, the external id that the provider uses and
 * the code riders know it by (its short name, or its long name when it has none).
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if the external id or the code is blank
 */
@ValueObject
public record SynchronizedLine(Long lineId, String externalId, String code) {

    public SynchronizedLine {
        Objects.requireNonNull(lineId, "line id should not be null");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        Objects.requireNonNull(code, "code should not be null");
        if (code.isBlank()) throw new IllegalArgumentException("code should not be blank");
    }
}
