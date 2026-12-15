package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * Changes to apply to a {@link Line}. A {@code null} component means "no change", so a change can give a line a
 * new geometry but cannot remove it.
 */
@ValueObject
public record LineChanges(LineName name, LineType type, LineColors colors, LineGeometry geometry) {

    public LineChanges {
        if (name == null && type == null && colors == null && geometry == null) {
            throw new IllegalArgumentException("at least one change must be declared");
        }
    }

    /** Changes that do not touch the geometry. */
    public LineChanges(LineName name, LineType type, LineColors colors) {
        this(name, type, colors, null);
    }
}
