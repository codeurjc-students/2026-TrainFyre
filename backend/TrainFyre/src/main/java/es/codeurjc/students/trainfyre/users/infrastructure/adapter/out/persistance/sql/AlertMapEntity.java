package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The copy of a map of the network module, with the id that module gave it. */
@Entity
@Table(
        name = "user_alert_maps",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_alert_maps_source", columnNames = {"provider", "external_id"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlertMapEntity {

    @Id
    @Column(name = "map_id", nullable = false)
    private UUID mapId;

    @Column(nullable = false)
    private String provider;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String timezone;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_alert_map_lines", joinColumns = @JoinColumn(name = "map_id"))
    private List<AlertLineEmbeddable> lines = new ArrayList<>();

    AlertMapEntity(AlertMap map) {
        this.mapId = map.mapId();
        this.provider = map.source().provider();
        this.externalId = map.source().externalId();
        this.name = map.name();
        this.timezone = map.timezone().getId();
        this.lines = new ArrayList<>(map.lines().stream().map(AlertLineEmbeddable::new).toList());
    }

    AlertMap toDomain() {
        return new AlertMap(mapId, new DataSource(provider, externalId), name, ZoneId.of(timezone),
                lines.stream().map(AlertLineEmbeddable::toDomain).toList());
    }
}
