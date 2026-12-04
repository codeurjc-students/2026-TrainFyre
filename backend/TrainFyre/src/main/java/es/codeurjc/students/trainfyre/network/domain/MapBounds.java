package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * The rectangle that frames a map, from its south-west to its north-east corner. The south-west corner cannot be
 * north or east of the north-east one; a rectangle that crosses the antimeridian is not supported.
 */
@ValueObject
public record MapBounds(Coordinate southWest, Coordinate northEast) {

    public MapBounds {
        Objects.requireNonNull(southWest, "southWest should not be null");
        Objects.requireNonNull(northEast, "northEast should not be null");
        if (southWest.latitude() > northEast.latitude() || southWest.longitude() > northEast.longitude()) {
            throw new IllegalArgumentException("southWest should not be north or east of northEast");
        }
    }
}
