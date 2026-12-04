package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;
import java.util.Objects;

/**
 * Where a line runs on the map, as one or more paths: one for each direction, branch or variant, so none of them
 * has to be chosen over the others. The paths keep their order.
 */
@ValueObject
public record LineGeometry(List<LinePath> paths) {

    public LineGeometry {
        Objects.requireNonNull(paths, "paths should not be null");
        paths = List.copyOf(paths);
        if (paths.isEmpty()) {
            throw new IllegalArgumentException("paths should not be empty");
        }
    }
}
