package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;

/**
 * A line drawn on the map: the points a vehicle goes through, in order. Two paths with the same points in a
 * different order are different paths, because they draw a different line.
 */
@ValueObject
public record LinePath(List<GeoPoint> points) {
}
