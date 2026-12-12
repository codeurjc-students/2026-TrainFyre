package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.event.annotation.DomainEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A data provider has reported a map with all its lines. It carries the whole map, so whoever listens decides
 * whether it is new, a change of one it already has or the same one, using {@code provider} and
 * {@code externalId}. The lines are copied, so changing the list given afterwards does not change the report;
 * their order is kept as given but does not matter when comparing. A map may have no lines, as in the network
 * module. The bounds that frame the map are optional: none means that the provider does not know them.
 *
 * @throws NullPointerException if any value, or any line, is {@code null}
 * @throws IllegalArgumentException if {@code provider} or {@code externalId} is blank, or two lines share an external id
 */
@DomainEvent
public record NetworkMapReported(String provider, String externalId, MapDescription description, MapBounds bounds, List<ReportedLine> lines) {

    public NetworkMapReported {
        Objects.requireNonNull(provider, "provider should not be null");
        if (provider.isBlank()) throw new IllegalArgumentException("provider should not be blank");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(lines, "lines should not be null");
        lines = List.copyOf(lines);
        ensureLinesAreNotRepeated(lines);
    }

    /** A report whose provider does not know the bounds of the map. */
    public NetworkMapReported(String provider, String externalId, MapDescription description, List<ReportedLine> lines) {
        this(provider, externalId, description, null, lines);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof NetworkMapReported that
                && provider.equals(that.provider)
                && externalId.equals(that.externalId)
                && description.equals(that.description)
                && Objects.equals(bounds, that.bounds)
                && Set.copyOf(lines).equals(Set.copyOf(that.lines));
    }

    @Override
    public int hashCode() {
        return Objects.hash(provider, externalId, description, bounds, Set.copyOf(lines));
    }

    private static void ensureLinesAreNotRepeated(List<ReportedLine> lines) {
        Set<String> externalIds = new HashSet<>();
        for (ReportedLine line : lines) {
            if (!externalIds.add(line.externalId())) {
                throw new IllegalArgumentException("line external ids should not be duplicated: " + line.externalId());
            }
        }
    }
}
