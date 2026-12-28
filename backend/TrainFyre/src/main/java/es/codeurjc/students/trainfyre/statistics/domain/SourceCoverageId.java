package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A source of a provider on a day, which is a UTC date because a source is read for maps of any time zone.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record SourceCoverageId(String provider, SourceKind kind, LocalDate date) {

    public SourceCoverageId {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(kind, "kind should not be null");
        Objects.requireNonNull(date, "date should not be null");
    }
}
