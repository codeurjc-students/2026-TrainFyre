package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;

/**
 * The lines of a map that an incidence affects, identified by the external ids of the data provider so the
 * incidence does not depend on the ids of this system. The map is the pair {@code provider} and
 * {@code mapExternalId}; each line is identified by its external id inside that map.
 */
@ValueObject
public record AffectedNetwork(String provider, String mapExternalId, List<String> lineExternalIds) {
}
