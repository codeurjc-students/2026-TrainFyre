package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * Changes to apply to a {@link Line}. A {@code null} component means "no change", so a change can give a line a
 * new geometry or new stops but cannot remove them.
 */
@ValueObject
public record LineChanges(LineName name, LineType type, LineColors colors, LineGeometry geometry, LineStops stops) {

    public LineChanges {
        if (name == null && type == null && colors == null && geometry == null && stops == null) {
            throw new IllegalArgumentException("at least one change must be declared");
        }
    }

    /** Changes that do not touch the stops. */
    public LineChanges(LineName name, LineType type, LineColors colors, LineGeometry geometry) {
        this(name, type, colors, geometry, null);
    }

    /** Changes that do not touch the geometry nor the stops. */
    public LineChanges(LineName name, LineType type, LineColors colors) {
        this(name, type, colors, null);
    }
}
