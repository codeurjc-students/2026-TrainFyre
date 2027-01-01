package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * A map of the network module that statistics are made for, with the ids that module gave to the map and its lines
 * and the time zone that its days follow. It is what statistics know about the network, so they can turn the external
 * ids of an incidence into internal ones and know which maps and lines to generate statistics for, without asking
 * the network module. It keeps only the lines the map has now; the statistics of the ones it lost are kept.
 * <p>
 * A map that was removed is inactive and has no lines. The lines are copied and cannot be modified.
 *
 * @throws NullPointerException if any value, or any line, is {@code null}
 * @throws IllegalArgumentException if the provider or the external id is blank, two lines share a line id or an
 *         external id, or an inactive map has lines
 */
@AggregateRoot
public record TrackedMap(@Identity UUID mapId, String provider, String externalId, ZoneId timezone, List<TrackedLine> lines, boolean active) {

    public TrackedMap {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(provider, "provider should not be null");
        if (provider.isBlank()) throw new IllegalArgumentException("provider should not be blank");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        Objects.requireNonNull(timezone, "timezone should not be null");
        Objects.requireNonNull(lines, "lines should not be null");
        lines = List.copyOf(lines);
        requireDistinctLines(lines);
        if (!active && !lines.isEmpty()) throw new IllegalArgumentException("an inactive map should not have lines");
    }

    /** An active map with the given lines. */
    public static TrackedMap of(UUID mapId, String provider, String externalId, ZoneId timezone, List<TrackedLine> lines) {
        return new TrackedMap(mapId, provider, externalId, timezone, lines, true);
    }

    /** What has statistics of its own: the whole map and each of its lines. */
    public List<StatisticTarget> targets() {
        return Stream.<StatisticTarget>concat(
                Stream.of(new MapTarget(mapId)), lines.stream().map(line -> new LineTarget(mapId, line.lineId()))).toList();
    }

    /**
     * The line id of the line that the provider identifies with the external id.
     *
     * @throws NullPointerException if the external id is {@code null}
     */
    public Optional<Long> lineIdOf(String lineExternalId) {
        return lineOf(lineExternalId).map(TrackedLine::lineId);
    }

    /** The external id of one of its lines, or empty if it does not have it. */
    public Optional<String> externalIdOf(Long lineId) {
        return lines.stream().filter(line -> line.lineId().equals(lineId)).map(TrackedLine::externalId).findFirst();
    }

    /**
     * The codes riders know the lines by, in the order of the map. After them go the lines that the map does not have,
     * or has no longer, with the external id of the provider.
     *
     * @throws NullPointerException if the external ids are {@code null}
     */
    public List<String> codesOf(List<String> lineExternalIds) {
        Objects.requireNonNull(lineExternalIds, "line external ids should not be null");

        return Stream.concat(
                lines.stream().filter(line -> lineExternalIds.contains(line.externalId())).map(TrackedLine::code),
                lineExternalIds.stream().filter(id -> lineOf(id).isEmpty())).toList();
    }

    /** The same map, inactive and without lines. */
    public TrackedMap removed() {
        return new TrackedMap(mapId, provider, externalId, timezone, List.of(), false);
    }

    private Optional<TrackedLine> lineOf(String lineExternalId) {
        Objects.requireNonNull(lineExternalId, "line external id should not be null");

        return lines.stream()
                .filter(line -> line.externalId().equals(lineExternalId))
                .findFirst();
    }

    private static void requireDistinctLines(List<TrackedLine> lines) {
        Set<Long> lineIds = new HashSet<>();
        Set<String> externalIds = new HashSet<>();
        for (TrackedLine line : lines) {
            if (!lineIds.add(line.lineId())) throw new IllegalArgumentException("line ids should not be repeated: " + line.lineId());
            if (!externalIds.add(line.externalId())) throw new IllegalArgumentException("line external ids should not be repeated: " + line.externalId());
        }
    }
}
