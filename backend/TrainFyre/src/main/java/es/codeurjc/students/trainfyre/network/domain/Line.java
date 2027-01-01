package es.codeurjc.students.trainfyre.network.domain;

import lombok.Getter;
import org.jmolecules.ddd.annotation.Entity;
import org.jmolecules.ddd.annotation.Identity;

import java.util.Objects;

/**
 * Line of a {@link TransportMap}. Its external id never changes and identifies it within its map. Its
 * {@link LineId} is absent until the line is persisted, so a created line has no id. What is known of it is its
 * {@link LineData}, which can only be changed through the {@link TransportMap} it belongs to.
 * <p>
 * It does not define {@code equals} and {@code hashCode}, so two instances are equal only if they are the
 * same object.
 */
@Entity
@Getter
public final class Line {

    @Identity
    private final LineId id;
    private final String externalId;
    private LineData data;

    private Line(LineId id, String externalId, LineData data) {
        this.id = id;
        this.externalId = normalizeExternalId(externalId);
        this.data = Objects.requireNonNull(data, "line data should not be null");
    }

    /**
     * Creates a line without geometry or stops that has not been persisted yet. If {@code colors} is {@code null},
     * {@link LineColors#defaultFor(String)} is used.
     *
     * @throws NullPointerException if {@code externalId}, {@code name} or {@code type} is {@code null}
     * @throws IllegalArgumentException if {@code externalId} is empty or blank
     */
    public static Line createLine(String externalId, LineName name, LineType type, LineColors colors) {
        LineColors resolvedColors = colors != null ? colors : LineColors.defaultFor(normalizeExternalId(externalId));

        return createLine(externalId, new LineData(name, type, resolvedColors));
    }

    /**
     * Creates a line that has not been persisted yet, so it has no {@link LineId}. The external id is stripped.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if {@code externalId} is empty or blank
     */
    public static Line createLine(String externalId, LineData data) {
        return new Line(null, externalId, data);
    }

    /**
     * Rebuilds a persisted line. The external id is stripped.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if {@code externalId} is empty or blank
     */
    public static Line reconstitute(LineId id, String externalId, LineData data) {
        Objects.requireNonNull(id, "id should not be null");

        return new Line(id, externalId, data);
    }

    /**
     * Strips an external id. It is the single definition of a valid external id: {@link TransportMap} uses
     * it to normalize the external ids it searches, and the application layer uses it to normalize the ones
     * it receives, so every layer agrees on what identifies a line.
     *
     * @throws NullPointerException if {@code externalId} is {@code null}
     * @throws IllegalArgumentException if {@code externalId} is empty or blank
     */
    public static String normalizeExternalId(String externalId) {
        Objects.requireNonNull(externalId, "external id should not be null");

        String normalized = externalId.strip();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("external id cannot be blank");
        }
        return normalized;
    }

    public LineName getName() {
        return data.name();
    }

    public LineType getType() {
        return data.type();
    }

    public LineColors getColors() {
        return data.colors();
    }

    /** Where the line runs on the map, or {@code null} if its provider does not give it. */
    public LineGeometry getGeometry() {
        return data.geometry();
    }

    /** Where the line stops, or {@code null} if its provider does not give it. */
    public LineStops getStops() {
        return data.stops();
    }

    /**
     * Replaces the data. It is package-private on purpose: only {@link TransportMap} may call it, which
     * {@code LineEncapsulationArchitectureTest} enforces.
     *
     * @return whether the line changes
     */
    boolean replaceData(LineData newData) {
        boolean changes = !data.equals(newData);
        data = newData;
        return changes;
    }
}
