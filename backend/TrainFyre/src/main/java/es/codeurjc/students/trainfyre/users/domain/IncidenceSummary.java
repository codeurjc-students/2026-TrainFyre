package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * What an incidence is about, as the statistics module tells it: its name, its summary, and the names of the
 * constants of its severity and its cause.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record IncidenceSummary(String name, String summary, String severity, String cause) {

    public IncidenceSummary {
        Objects.requireNonNull(name, "name should not be null");
        Objects.requireNonNull(summary, "summary should not be null");
        Objects.requireNonNull(severity, "severity should not be null");
        Objects.requireNonNull(cause, "cause should not be null");
    }
}
