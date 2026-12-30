package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A line of a reported map, identified inside it by the external id of the provider, which is stripped but keeps
 * its case. The colors are optional because providers may not publish them; the listener decides which ones the
 * line gets then. The geometry, where the line runs, is optional too: none means that the provider does not
 * publish it. So are its stops.
 *
 * @throws NullPointerException if {@code externalId}, {@code name} or {@code mode} is {@code null}
 * @throws IllegalArgumentException if {@code externalId} is empty or blank
 */
@ValueObject
public record ReportedLine(String externalId, LineName name, TransportMode mode, LineColors colors, LineGeometry geometry, LineStops stops) {

    public ReportedLine {
        Objects.requireNonNull(externalId, "external id should not be null");
        externalId = externalId.strip();
        if (externalId.isEmpty()) throw new IllegalArgumentException("external id should not be empty or blank");
        Objects.requireNonNull(name, "name should not be null");
        Objects.requireNonNull(mode, "mode should not be null");
    }

    /** A line whose provider does not publish its stops. */
    public ReportedLine(String externalId, LineName name, TransportMode mode, LineColors colors, LineGeometry geometry) {
        this(externalId, name, mode, colors, geometry, null);
    }

    /** A line whose provider does not publish where it runs or stops. */
    public ReportedLine(String externalId, LineName name, TransportMode mode, LineColors colors) {
        this(externalId, name, mode, colors, null);
    }
}
