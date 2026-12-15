package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * The lines of a map that an incidence affects, identified by the external ids of the data provider so the
 * incidence does not depend on the ids of this system. The map is the pair {@code provider} and
 * {@code mapExternalId}; each line is identified by its external id inside that map. The list is copied, so
 * changing the one given afterwards does not change the value. The order of the lines is kept as given but does
 * not matter when comparing: {@code C2, C3} and {@code C3, C2} are the same network.
 */
@ValueObject
public record AffectedNetwork(String provider, String mapExternalId, List<String> lineExternalIds) {

    public AffectedNetwork {
        requireText(provider, "provider");
        requireText(mapExternalId, "map external id");
        if (lineExternalIds == null) throw new IllegalArgumentException("line external ids should not be null");
        if (lineExternalIds.isEmpty()) throw new IllegalArgumentException("line external ids should not be an empty list");
        lineExternalIds.forEach(lineExternalId -> requireText(lineExternalId, "line external id"));
        if (new HashSet<>(lineExternalIds).size() != lineExternalIds.size()) {
            throw new IllegalArgumentException("line external ids should not be duplicated");
        }
        lineExternalIds = List.copyOf(lineExternalIds);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AffectedNetwork that
                && provider.equals(that.provider)
                && mapExternalId.equals(that.mapExternalId)
                && Set.copyOf(lineExternalIds).equals(Set.copyOf(that.lineExternalIds));
    }

    @Override
    public int hashCode() {
        return Objects.hash(provider, mapExternalId, Set.copyOf(lineExternalIds));
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " should not be null or blank");
    }
}
