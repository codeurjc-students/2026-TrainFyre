package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A line of a tracked map: the id that the network module gave it, which is the one statistics use, and the external
 * id that the provider uses, which is the one incidences use.
 *
 * @throws NullPointerException if the line id or the external id is {@code null}
 * @throws IllegalArgumentException if the external id is blank
 */
@ValueObject
public record TrackedLine(Long lineId, String externalId) {

    public TrackedLine {
        Objects.requireNonNull(lineId, "line id should not be null");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
    }
}
