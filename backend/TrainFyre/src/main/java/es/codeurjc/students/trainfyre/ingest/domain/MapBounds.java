package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * The rectangle that frames a map, from its south-west to its north-east corner. The south-west corner cannot be
 * north or east of the north-east one; a rectangle that crosses the antimeridian is not supported.
 */
@ValueObject
public record MapBounds(GeoPoint southWest, GeoPoint northEast) {
}
