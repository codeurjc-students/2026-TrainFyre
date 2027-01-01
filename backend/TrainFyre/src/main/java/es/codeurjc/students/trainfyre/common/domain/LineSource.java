package es.codeurjc.students.trainfyre.common.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * A line, as it is known in the outside world: the map where it is and how the publisher of that map identifies it.
 * <p>
 * The external id is stripped and keeps its case. It cannot be blank.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if the external id is blank
 */
@ValueObject
public record LineSource(DataSource map, String externalId) {
}
