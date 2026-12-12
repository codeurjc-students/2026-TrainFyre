package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;

/**
 * Where a line runs on the map, as one or more paths: one for each direction, branch or variant, so none of them
 * has to be chosen over the others. The paths keep their order.
 */
@ValueObject
public record LineGeometry(List<LinePath> paths) {
}
