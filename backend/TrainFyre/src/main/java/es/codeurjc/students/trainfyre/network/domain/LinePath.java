package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;
import java.util.Objects;

/**
 * A line drawn on the map: the points a vehicle goes through, in order. Two paths with the same points in a
 * different order are different paths, because they draw a different line.
 */
@ValueObject
public record LinePath(List<Coordinate> points) {

    private static final int MIN_POINTS = 2;

    public LinePath {
        Objects.requireNonNull(points, "points should not be null");
        points = List.copyOf(points);
        if (points.size() < MIN_POINTS) {
            throw new IllegalArgumentException("points should have at least " + MIN_POINTS + " points");
        }
    }
}
