package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * A stored map of the network. The lines are a JSON column, because they are always read and replaced together with
 * the map. Maps that were removed stay, inactive, so a source can be used again by a new map.
 */
@Entity
@Table(name = "tracked_map", indexes = @Index(name = "idx_tracked_map_source", columnList = "provider, external_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrackedMapEntity {

    @Id
    private UUID id;

    @Column(name = "provider", nullable = false)
    private String provider;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(name = "timezone", nullable = false)
    private String timezone;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "lines", nullable = false)
    private List<TrackedLineJson> lines;

    @Column(name = "active", nullable = false)
    private boolean active;

    public TrackedMapEntity(TrackedMap map) {
        this.id = map.mapId();
        this.provider = map.provider();
        this.externalId = map.externalId();
        this.timezone = map.timezone().getId();
        this.lines = map.lines().stream().map(line -> new TrackedLineJson(line.lineId(), line.externalId())).toList();
        this.active = map.active();
    }

    public TrackedMap toDomain() {
        return new TrackedMap(
                id,
                provider,
                externalId,
                ZoneId.of(timezone),
                lines.stream().map(line -> new TrackedLine(line.lineId(), line.externalId())).toList(),
                active);
    }
}
