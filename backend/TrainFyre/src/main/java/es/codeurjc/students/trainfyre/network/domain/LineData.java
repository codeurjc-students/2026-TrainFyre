package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * What is known of a {@link Line} apart from its ids. The geometry, where the line runs on the map, and the stops are
 * {@code null} when the provider does not give them.
 *
 * @throws NullPointerException if the name, the type or the colors are {@code null}
 */
@ValueObject
public record LineData(LineName name, LineType type, LineColors colors, LineGeometry geometry, LineStops stops) {

    public LineData {
        Objects.requireNonNull(name, "name should not be null");
        Objects.requireNonNull(type, "line type should not be null");
        Objects.requireNonNull(colors, "line colors should not be null");
    }

    /** The data of a line without geometry or stops. */
    public LineData(LineName name, LineType type, LineColors colors) {
        this(name, type, colors, null, null);
    }

    /** The data after a report of the provider. If the report has no geometry or no stops, the ones of this data are kept. */
    LineData reportedAs(LineData reported) {
        throw new UnsupportedOperationException();
    }

    /** The data with the components of the changes that are not {@code null}. */
    LineData with(LineChanges changes) {
        throw new UnsupportedOperationException();
    }

    LineData withoutGeometry() {
        throw new UnsupportedOperationException();
    }
}
