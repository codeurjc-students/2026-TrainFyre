package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;
import java.util.Objects;

/**
 * The little that is told of an incidence to whoever has not opened it yet: the lines, by the code riders know them by,
 * what happens and how serious it is.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record IncidencePreview(List<String> lineCodes, Description description, Severity severity) {

    public IncidencePreview {
        lineCodes = List.copyOf(lineCodes);
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(severity, "severity should not be null");
    }
}
