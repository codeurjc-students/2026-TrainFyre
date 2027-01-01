package es.codeurjc.students.trainfyre.network.domain;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Aggregate root of a transport map and the {@link Line}s that belong to it. Two maps are equal when they
 * have the same {@link MapId}.
 * <p>
 * A line has two identities: its {@link LineId}, which is absent until the line is persisted, and its
 * external id, which is always present. Both are unique within the map, and the map indexes its lines by
 * each of them. Lines can only be modified through this class.
 * <p>
 * The map may also have {@link MapBounds}, the rectangle that frames it, which is optional and
 * {@link #getMapBounds()} returns {@code null} when the map has none.
 * <p>
 * The {@code version} is the optimistic locking token of the persistence: it is {@code null} until the map
 * is persisted, it is not part of the equality and no operation of the map changes it.
 * <p>
 * The operations on an existing map that receive an {@code Instant now} reject one earlier than
 * {@code lastUpdatedAt} with an {@link OutdatedUpdateException}, accept one equal to it, and set it as the
 * new {@code lastUpdatedAt} when they succeed. An operation that is rejected leaves the map unchanged.
 * Instances are not thread-safe.
 */
@AggregateRoot
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class TransportMap {

    private static final String MAP_METADATA_REQUIRED = "map metadata should not be null";

    @Identity
    @Getter
    @EqualsAndHashCode.Include
    private final MapId id;
    @Getter
    private final Long version;
    @Getter
    private MapMetadata mapMetadata;
    @Getter
    private MapBounds mapBounds;
    @Getter
    private Instant lastUpdatedAt;
    private final Map<LineId, Line> lines = new HashMap<>();
    private final Map<String, Line> linesByExternalId = new HashMap<>();

    private TransportMap(MapId id, Long version, MapMetadata mapMetadata, MapBounds mapBounds, Instant lastUpdatedAt) {
        this.id = id;
        this.version = version;
        this.mapMetadata = mapMetadata;
        this.mapBounds = mapBounds;
        this.lastUpdatedAt = lastUpdatedAt;
    }

    /**
     * Creates a map without lines and with a generated {@link MapId}. Its {@code lastUpdatedAt} is {@code now}.
     *
     * @throws NullPointerException if any argument is {@code null}
     */
    public static TransportMap createTransportMap(MapMetadata mapMetadata, Instant now) {
        return createTransportMap(mapMetadata, List.of(), now);
    }

    /**
     * Creates a map with a generated {@link MapId} and the given lines, which do not need an id yet.
     * The collection is copied: changing it afterwards does not change the map. The {@code lastUpdatedAt}
     * of the map is {@code now}.
     *
     * @throws NullPointerException if any argument, or any line, is {@code null}
     * @throws DuplicateLineException if two lines have the same external id or the same {@link LineId}
     */
    public static TransportMap createTransportMap(MapMetadata mapMetadata, Collection<Line> lines, Instant now) {
        return createTransportMap(mapMetadata, null, lines, now);
    }

    /**
     * Creates a map like {@link #createTransportMap(MapMetadata, Collection, Instant)} that also has the
     * {@link MapBounds} that frame it, which are optional.
     *
     * @throws NullPointerException if any argument but {@code mapBounds}, or any line, is {@code null}
     * @throws DuplicateLineException if two lines have the same external id or the same {@link LineId}
     */
    public static TransportMap createTransportMap(MapMetadata mapMetadata, MapBounds mapBounds, Collection<Line> lines, Instant now) {
        return build(MapId.generate(), null, mapMetadata, mapBounds, now, lines);
    }

    /**
     * Rebuilds a map that was already persisted, so the id, the version and the last update are given and
     * every line must already have a {@link LineId}. The collection is copied.
     *
     * @throws NullPointerException if any argument, or any line, is {@code null}
     * @throws IllegalArgumentException if any line has no id
     * @throws DuplicateLineException if two lines have the same external id or the same {@link LineId}
     */
    public static TransportMap reconstitute(MapId id, Long version, MapMetadata mapMetadata, Instant lastUpdatedAt, Collection<Line> lines) {
        return reconstitute(id, version, mapMetadata, null, lastUpdatedAt, lines);
    }

    /**
     * Rebuilds a persisted map like {@link #reconstitute(MapId, Long, MapMetadata, Instant, Collection)} that
     * also has the {@link MapBounds} that frame it, which are optional.
     *
     * @throws NullPointerException if any argument but {@code mapBounds}, or any line, is {@code null}
     * @throws IllegalArgumentException if any line has no id
     * @throws DuplicateLineException if two lines have the same external id or the same {@link LineId}
     */
    public static TransportMap reconstitute(MapId id, Long version, MapMetadata mapMetadata, MapBounds mapBounds, Instant lastUpdatedAt, Collection<Line> lines) {
        Objects.requireNonNull(version, "version should not be null");
        Objects.requireNonNull(lines, "lines should not be null");
        lines.forEach(TransportMap::requirePersisted);

        return build(id, version, mapMetadata, mapBounds, lastUpdatedAt, lines);
    }

    /**
     * Lines of the map that have a {@link LineId}. It is an unmodifiable view that reflects later changes
     * of the map.
     */
    public Collection<Line> lines() {
        return Collections.unmodifiableCollection(lines.values());
    }

    /**
     * All the lines of the map, including the ones without a {@link LineId}. It is an unmodifiable view
     * that reflects later changes of the map.
     */
    public Collection<Line> linesByExternalId() {
        return Collections.unmodifiableCollection(linesByExternalId.values());
    }

    /**
     * Finds the line that a reference identifies.
     *
     * @throws NullPointerException if {@code line} is {@code null}
     * @throws LineNotFoundException if the map does not have that line
     */
    public Line findLine(LineRef line) {
        throw new UnsupportedOperationException();
    }

    /**
     * Finds a line by its {@link LineId}. A line that has no id can only be found by its external id.
     *
     * @throws NullPointerException if {@code lineId} is {@code null}
     * @throws LineNotFoundException if the map has no line with that id
     */
    public Line findLine(LineId lineId) {
        Objects.requireNonNull(lineId, "line id should not be null");

        Line line = lines.get(lineId);
        if (line == null) {
            throw new LineNotFoundException("no line with id " + lineId.value() + " exists");
        }
        return line;
    }

    /**
     * Finds a line by its external id. The external id is stripped but it is case sensitive.
     *
     * @throws NullPointerException if {@code externalId} is {@code null}
     * @throws IllegalArgumentException if {@code externalId} is empty or blank
     * @throws LineNotFoundException if the map has no line with that external id
     */
    public Line findLine(String externalId) {
        String normalizedExternalId = Line.normalizeExternalId(externalId);

        Line line = linesByExternalId.get(normalizedExternalId);
        if (line == null) {
            throw new LineNotFoundException("no line with external id " + normalizedExternalId + " exists");
        }
        return line;
    }

    /**
     * Replaces the whole {@link MapMetadata} of the map, so an optional value that is {@code null} in the new
     * metadata is cleared. The {@code source} can be replaced too.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     */
    public void updateMetadata(MapMetadata mapMetadata, Instant now) {
        Objects.requireNonNull(mapMetadata, MAP_METADATA_REQUIRED);
        requireNotBeforeLastUpdate(now);

        this.mapMetadata = mapMetadata;
        this.lastUpdatedAt = now;
    }

    /**
     * Replaces the {@link MapBounds} that frame the map, or gives them to a map that had none, and sets {@code now}
     * as the last update.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     */
    public void updateBounds(MapBounds mapBounds, Instant now) {
        Objects.requireNonNull(mapBounds, "map bounds should not be null");
        requireNotBeforeLastUpdate(now);

        this.mapBounds = mapBounds;
        this.lastUpdatedAt = now;
    }

    /**
     * Removes the {@link MapBounds} that frame the map and sets {@code now} as the last update. A map that has
     * none is left as it is, with its last update too, so clearing is idempotent.
     *
     * @throws NullPointerException if {@code now} is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     */
    public void clearBounds(Instant now) {
        requireNotBeforeLastUpdate(now);

        if (mapBounds != null) {
            this.mapBounds = null;
            this.lastUpdatedAt = now;
        }
    }

    /**
     * Removes the geometry of the line with the given {@link LineId} and sets {@code now} as the last update. A
     * line that has none is left as it is, with the last update of the map too, so clearing is idempotent.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws LineNotFoundException if the map has no line with that id
     */
    public void clearLineGeometry(LineRef line, Instant now) {
        throw new UnsupportedOperationException();
    }

    public void updateLine(LineRef line, LineChanges lineChanges, Instant now) {
        throw new UnsupportedOperationException();
    }

    public void removeLine(LineRef line, Instant now) {
        throw new UnsupportedOperationException();
    }

    public void clearLineGeometry(LineId lineId, Instant now) {
        requireNotBeforeLastUpdate(now);

        clearGeometry(findLine(lineId), now);
    }

    /**
     * Removes the geometry of the line with the given external id, which is stripped and case sensitive, and
     * sets {@code now} as the last update. A line that has none is left as it is, with the last update of the
     * map too, so clearing is idempotent.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if {@code externalId} is empty or blank
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws LineNotFoundException if the map has no line with that external id
     */
    public void clearLineGeometry(String externalId, Instant now) {
        requireNotBeforeLastUpdate(now);

        clearGeometry(findLine(externalId), now);
    }

    private void clearGeometry(Line line, Instant now) {
        if (line.clearGeometry()) {
            this.lastUpdatedAt = now;
        }
    }

    /**
     * Adds a line without changing {@code lastUpdatedAt}. Use {@link #addLine(Line, Instant)} to record the
     * change as an update of the map. A line without a {@link LineId} is only indexed by its external id.
     *
     * @throws NullPointerException if {@code line} is {@code null}
     * @throws DuplicateLineException if the map already has a line with the same external id or {@link LineId}
     */
    public void addLine(Line line) {
        index(line);
    }

    /**
     * Adds a line and sets {@code now} as the last update of the map. A line without a {@link LineId} is
     * only indexed by its external id.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws DuplicateLineException if the map already has a line with the same external id or {@link LineId}
     */
    public void addLine(Line line, Instant now) {
        requireNotBeforeLastUpdate(now);

        index(line);
        this.lastUpdatedAt = now;
    }

    /**
     * Applies the changes to the line with the given {@link LineId}. Only the components of the changes
     * that are not {@code null} are applied, and the ids of the line never change.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws LineNotFoundException if the map has no line with that id
     */
    public void updateLine(LineId lineId, LineChanges lineChanges, Instant now) {
        requireNotBeforeLastUpdate(now);

        applyChanges(findLine(lineId), lineChanges, now);
    }

    /**
     * Applies the changes to the line with the given external id, which is stripped and case sensitive. Only
     * the components of the changes that are not {@code null} are applied, and the ids of the line never change.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if {@code externalId} is empty or blank
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws LineNotFoundException if the map has no line with that external id
     */
    public void updateLine(String externalId, LineChanges lineChanges, Instant now) {
        requireNotBeforeLastUpdate(now);

        applyChanges(findLine(externalId), lineChanges, now);
    }

    /**
     * Removes the line with the given {@link LineId} from the map. A line with the same ids can be added
     * again afterwards.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws LineNotFoundException if the map has no line with that id
     */
    public void removeLine(LineId lineId, Instant now) {
        requireNotBeforeLastUpdate(now);

        remove(findLine(lineId), now);
    }

    /**
     * Removes the line with the given external id, which is stripped and case sensitive, from the map.
     * A line with the same ids can be added again afterwards.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if {@code externalId} is empty or blank
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws LineNotFoundException if the map has no line with that external id
     */
    public void removeLine(String externalId, Instant now) {
        requireNotBeforeLastUpdate(now);

        remove(findLine(externalId), now);
    }

    /**
     * Makes the map match what its provider reports: it replaces the metadata if it differs, adds the reported
     * lines the map does not have and updates the name, type and colors of the ones it has, which are matched
     * by external id and keep their ids. The ids of the reported lines are ignored. The lines that the report
     * does not mention are kept, because the provider may omit a line for a while and the subscriptions refer
     * to lines by id. Only if something changed, {@code now} becomes the last update. The input is checked
     * before anything changes, so a rejected call leaves the map unchanged. It reports no bounds, so the ones
     * of the map are kept, and the geometry of the lines follows the rule of
     * {@link #synchronizeWith(MapMetadata, MapBounds, Collection, Instant)}.
     *
     * @return whether anything changed
     * @throws NullPointerException if any argument, or any line, is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws DuplicateLineException if two reported lines have the same external id
     */
    public boolean synchronizeWith(MapMetadata mapMetadata, Collection<Line> reportedLines, Instant now) {
        return synchronizeWith(mapMetadata, null, reportedLines, now);
    }

    /**
     * Makes the map match what its provider reports, like {@link #synchronizeWith(MapMetadata, Collection, Instant)},
     * and also the bounds that frame it and the geometry and stops of its lines. A report with no bounds, or with a
     * line that has no geometry or no stops, means that the provider has no information and not that it must be erased, so the
     * stored ones are kept; the ones it gives replace the stored ones if they differ.
     *
     * @return whether anything changed
     * @throws NullPointerException if any argument but {@code mapBounds}, or any line, is {@code null}
     * @throws OutdatedUpdateException if {@code now} is earlier than the last update
     * @throws DuplicateLineException if two reported lines have the same external id
     */
    public boolean synchronizeWith(MapMetadata mapMetadata, MapBounds mapBounds, Collection<Line> reportedLines, Instant now) {
        Objects.requireNonNull(mapMetadata, MAP_METADATA_REQUIRED);
        Objects.requireNonNull(reportedLines, "reported lines should not be null");
        requireNotBeforeLastUpdate(now);
        List<Line> reported = List.copyOf(reportedLines);
        requireDistinctExternalIds(reported);

        boolean changed = !this.mapMetadata.equals(mapMetadata);
        this.mapMetadata = mapMetadata;
        if (mapBounds != null && !mapBounds.equals(this.mapBounds)) {
            this.mapBounds = mapBounds;
            changed = true;
        }
        for (Line line : reported) {
            changed |= synchronizeLine(line);
        }
        if (changed) {
            this.lastUpdatedAt = now;
        }
        return changed;
    }

    /**
     * The stops that the map has after a report: the ones where any of its lines stops, as they are reported or, if the
     * report does not have them, as they were stored. The map does not hold them, because there may be thousands and
     * almost nobody who reads a map needs them.
     *
     * @throws NullPointerException if any argument, or any stop, is {@code null}
     */
    public List<Stop> stopsOfItsLines(Collection<Stop> stored, Collection<Stop> reported) {
        Map<String, Stop> stops = new HashMap<>();
        stored.forEach(stop -> stops.put(stop.externalId(), stop));
        reported.forEach(stop -> stops.put(stop.externalId(), stop));

        return linesByExternalId.values().stream()
                .map(Line::getStops)
                .filter(Objects::nonNull)
                .flatMap(line -> line.stopExternalIds().stream())
                .distinct()
                .map(stops::get)
                .filter(Objects::nonNull)
                .toList();
    }

    private static TransportMap build(MapId id, Long version, MapMetadata mapMetadata, MapBounds mapBounds, Instant lastUpdatedAt, Collection<Line> lines) {
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(mapMetadata, MAP_METADATA_REQUIRED);
        Objects.requireNonNull(lastUpdatedAt, "last updated at should not be null");
        Objects.requireNonNull(lines, "lines should not be null");

        TransportMap map = new TransportMap(id, version, mapMetadata, mapBounds, lastUpdatedAt);
        lines.forEach(map::index);
        return map;
    }

    private static void requireDistinctExternalIds(List<Line> lines) {
        Set<String> externalIds = new HashSet<>();
        for (Line line : lines) {
            if (!externalIds.add(line.getExternalId())) {
                throw new DuplicateLineException("a line with external id " + line.getExternalId() + " is reported twice");
            }
        }
    }

    /** Adds the reported line or updates the one with its external id; returns whether the map changed. */
    private boolean synchronizeLine(Line reported) {
        Line stored = linesByExternalId.get(reported.getExternalId());
        if (stored == null) {
            index(Line.createLine(reported.getExternalId(), reported.getName(), reported.getType(), reported.getColors(), reported.getGeometry(), reported.getStops()));
            return true;
        }

        LineName name = differing(stored.getName(), reported.getName());
        LineType type = differing(stored.getType(), reported.getType());
        LineColors colors = differing(stored.getColors(), reported.getColors());
        LineGeometry geometry = reported.getGeometry() == null ? null : differing(stored.getGeometry(), reported.getGeometry());
        LineStops stops = reported.getStops() == null ? null : differing(stored.getStops(), reported.getStops());
        if (name == null && type == null && colors == null && geometry == null && stops == null) {
            return false;
        }

        stored.update(new LineChanges(name, type, colors, geometry, stops));
        return true;
    }

    /** The reported value if it differs from the stored one, which may be absent, and {@code null} if they are the same. */
    private static <T> T differing(T stored, T reported) {
        return reported.equals(stored) ? null : reported;
    }

    private static void requirePersisted(Line line) {
        Objects.requireNonNull(line, "line should not be null");
        if (line.getId() == null) {
            throw new IllegalArgumentException("a reconstituted line should have an id");
        }
    }

    private void index(Line line) {
        Objects.requireNonNull(line, "line should not be null");

        if (linesByExternalId.containsKey(line.getExternalId())) {
            throw new DuplicateLineException("a line with external id " + line.getExternalId() + " already exists");
        }
        if (line.getId() != null && lines.containsKey(line.getId())) {
            throw new DuplicateLineException("a line with id " + line.getId().value() + " already exists");
        }

        linesByExternalId.put(line.getExternalId(), line);
        if (line.getId() != null) {
            lines.put(line.getId(), line);
        }
    }

    private void unindex(Line line) {
        linesByExternalId.remove(line.getExternalId());
        if (line.getId() != null) {
            lines.remove(line.getId());
        }
    }

    private void applyChanges(Line line, LineChanges lineChanges, Instant now) {
        line.update(lineChanges);
        this.lastUpdatedAt = now;
    }

    private void remove(Line line, Instant now) {
        unindex(line);
        this.lastUpdatedAt = now;
    }

    private void requireNotBeforeLastUpdate(Instant now) {
        Objects.requireNonNull(now, "now should not be null");
        if (now.isBefore(lastUpdatedAt)) {
            throw new OutdatedUpdateException("now cannot be before the last update");
        }
    }
}
