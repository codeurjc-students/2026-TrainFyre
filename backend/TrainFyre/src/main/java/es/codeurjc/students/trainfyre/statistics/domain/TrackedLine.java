package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A line of a tracked map: the id that the network module gave it, which is the one statistics use, the external id
 * that the provider uses, which is the one incidences use, and the code riders know it by.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if the external id or the code is blank
 */
@ValueObject
public record TrackedLine(Long lineId, String externalId, String code) {

    public TrackedLine {
        Objects.requireNonNull(lineId, "line id should not be null");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        Objects.requireNonNull(code, "code should not be null");
        if (code.isBlank()) throw new IllegalArgumentException("code should not be blank");
    }
}
