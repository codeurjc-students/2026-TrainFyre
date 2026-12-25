package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.stream.Stream;

/**
 * Which incidences are wanted: the ones of a map, the ones that are current at an instant, or both. A map is identified
 * by its provider and its external id together, because two providers can use the same external id. What is
 * {@code null} does not filter.
 *
 * @throws IllegalArgumentException if only one of the two parts that identify the map is given, or one is blank
 */
@ValueObject
public record IncidenceFilter(String provider, String mapExternalId, Instant currentAt) {

    /** Every incidence. */
    public static final IncidenceFilter NONE = new IncidenceFilter(null, null, null);

    public IncidenceFilter {
        boolean anyMap = provider == null && mapExternalId == null;
        if (!anyMap && Stream.of(provider, mapExternalId).anyMatch(part -> part == null || part.isBlank())) {
            throw new IllegalArgumentException("provider and map external id should be given together and not be blank");
        }
    }

    /** Whether the incidence is one of the wanted ones. It is current from its start, included, to its end, not included. */
    public boolean matches(Incidence incidence) {
        return isOfTheMap(incidence.getAffectedNetwork()) && isCurrent(incidence.getOccurrence());
    }

    private boolean isOfTheMap(AffectedNetwork network) {
        return provider == null || provider.equals(network.provider()) && mapExternalId.equals(network.mapExternalId());
    }

    private boolean isCurrent(Occurrence occurrence) {
        return currentAt == null
                || !occurrence.timestamp().toInstant().isAfter(currentAt) && occurrence.endsAt().toInstant().isAfter(currentAt);
    }
}
