package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

/** The composite primary key of a stored stop. */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class StopEntityId implements Serializable {

    @Column(name = "map_id", nullable = false)
    private UUID mapId;

    @Column(name = "external_id", nullable = false)
    private String externalId;
}
