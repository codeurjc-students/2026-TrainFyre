package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * What riders are told about a version of an incidence: the lines it affects, from {@code start} to {@code end},
 * and what it is about. When it is {@code openEnded} nobody has said when it ends, so {@code end} is only a calculation
 * that should not be told. Version 0 is the incidence as it was created; any later one is an update.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code version} is negative or {@code end} is before {@code start}
 */
@ValueObject
public record IncidenceAlert(UUID incidenceId, long version, AlertedLines lines, Instant start, Instant end,
                             boolean openEnded, IncidenceSummary summary) {

    public IncidenceAlert {
        Objects.requireNonNull(incidenceId, "incidence id should not be null");
        Objects.requireNonNull(lines, "lines should not be null");
        Objects.requireNonNull(start, "start should not be null");
        Objects.requireNonNull(end, "end should not be null");
        Objects.requireNonNull(summary, "summary should not be null");
        if (version < 0) throw new IllegalArgumentException("version should not be negative");
        if (end.isBefore(start)) throw new IllegalArgumentException("end should not be before start");
    }

    /** Whether the alert is about the incidence as it was created rather than an update of it. */
    public boolean isNew() {
        return version == 0;
    }
}
