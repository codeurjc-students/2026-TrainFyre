package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;

/**
 * Which incidences are wanted: the ones of a map, the ones that are current at an instant, or both. What is {@code null} does
 * not filter.
 */
@ValueObject
public record IncidenceFilter(DataSource map, Instant currentAt) {

    /** Every incidence. */
    public static final IncidenceFilter NONE = new IncidenceFilter(null, null);


    /** Whether the incidence is one of the wanted ones. It is current from its start, included, to its end, not included. */
    public boolean matches(Incidence incidence) {
        return isOfTheMap(incidence.getAffectedNetwork()) && isCurrent(incidence.getOccurrence());
    }

    private boolean isOfTheMap(AffectedNetwork network) {
        return map == null || map.equals(network.map());
    }

    private boolean isCurrent(Occurrence occurrence) {
        return currentAt == null
                || !occurrence.timestamp().toInstant().isAfter(currentAt) && occurrence.endsAt().toInstant().isAfter(currentAt);
    }
}
