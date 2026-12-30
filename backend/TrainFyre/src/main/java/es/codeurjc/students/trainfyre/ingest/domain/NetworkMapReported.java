package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.event.annotation.DomainEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A data provider has reported a map with all its lines. It carries the whole map, so whoever listens decides
 * whether it is new, a change of one it already has or the same one, using {@code provider} and
 * {@code externalId}. The lines are copied, so changing the list given afterwards does not change the report;
 * their order is kept as given but does not matter when comparing. A map may have no lines, as in the network
 * module. The bounds that frame the map are optional: none means that the provider does not know them.
 * The stops are the ones of its lines, and there are none when the provider does not give them.
 *
 * @throws NullPointerException if any value, or any line, is {@code null}
 * @throws IllegalArgumentException if {@code provider} or {@code externalId} is blank, two lines or two stops share an
 * external id, or a line has a stop that is not in {@code stops}
 */
@DomainEvent
public record NetworkMapReported(String provider, String externalId, MapDescription description, MapBounds bounds, List<ReportedLine> lines,
                                 List<ReportedStop> stops) {

    public NetworkMapReported {
        Objects.requireNonNull(provider, "provider should not be null");
        if (provider.isBlank()) throw new IllegalArgumentException("provider should not be blank");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(lines, "lines should not be null");
        lines = List.copyOf(lines);
        ensureLinesAreNotRepeated(lines);
        stops = List.copyOf(Objects.requireNonNull(stops, "stops should not be null"));
        ensureStopsAreNotRepeated(stops);
        ensureLinesOnlyHaveStopsOfTheMap(lines, stops);
    }

    /** A report whose provider does not give the stops of the lines. */
    public NetworkMapReported(String provider, String externalId, MapDescription description, MapBounds bounds, List<ReportedLine> lines) {
        this(provider, externalId, description, bounds, lines, List.of());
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
                && Set.copyOf(lines).equals(Set.copyOf(that.lines))
                && Set.copyOf(stops).equals(Set.copyOf(that.stops));
    }

    @Override
    public int hashCode() {
        return Objects.hash(provider, externalId, description, bounds, Set.copyOf(lines), Set.copyOf(stops));
    }

    private static void ensureLinesAreNotRepeated(List<ReportedLine> lines) {
        Set<String> externalIds = new HashSet<>();
        for (ReportedLine line : lines) {
            if (!externalIds.add(line.externalId())) {
                throw new IllegalArgumentException("line external ids should not be duplicated: " + line.externalId());
            }
        }
    }

    private static void ensureStopsAreNotRepeated(List<ReportedStop> stops) {
        if (externalIdsOf(stops).size() < stops.size()) throw new IllegalArgumentException("stop external ids should not be duplicated");
    }

    private static void ensureLinesOnlyHaveStopsOfTheMap(List<ReportedLine> lines, List<ReportedStop> stops) {
        Set<String> externalIds = externalIdsOf(stops);
        for (ReportedLine line : lines) {
            if (line.stops() != null && !externalIds.containsAll(line.stops().stopExternalIds())) {
                throw new IllegalArgumentException("the line " + line.externalId() + " has a stop that is not of the map");
            }
        }
    }

    private static Set<String> externalIdsOf(List<ReportedStop> stops) {
        return stops.stream().map(ReportedStop::externalId).collect(Collectors.toSet());
    }
}
