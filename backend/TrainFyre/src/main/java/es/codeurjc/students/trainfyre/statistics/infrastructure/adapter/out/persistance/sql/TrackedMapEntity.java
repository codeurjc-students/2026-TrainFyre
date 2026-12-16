package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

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

import java.util.List;
import java.util.UUID;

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
        throw new UnsupportedOperationException("not implemented yet");
    }

    public TrackedMap toDomain() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
