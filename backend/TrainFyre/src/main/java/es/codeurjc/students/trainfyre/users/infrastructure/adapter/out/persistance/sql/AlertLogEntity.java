package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

/** A user was told about a version of an incidence. */
@Entity
@Table(name = "user_incidence_alerts")
@IdClass(AlertLogEntity.Key.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlertLogEntity {

    @Id
    @Column(name = "incidence_id", nullable = false)
    private UUID incidenceId;

    @Id
    @Column(name = "incidence_version", nullable = false)
    private long version;

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    AlertLogEntity(UUID incidenceId, long version, UUID userId) {
        this.incidenceId = incidenceId;
        this.version = version;
        this.userId = userId;
    }

    /** The key of a row: the incidence, its version and the user. */
    public record Key(UUID incidenceId, long version, UUID userId) implements Serializable {
    }
}
