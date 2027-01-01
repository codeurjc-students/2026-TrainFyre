package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.domain.TripId;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

/** The composite primary key of a stored trip. */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class TripEntityId implements Serializable {

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name = "provider", nullable = false)
    private String provider;

    @Column(name = "map_external_id", nullable = false)
    private String mapExternalId;

    @Column(name = "trip_external_id", nullable = false)
    private String tripExternalId;

    public static TripEntityId of(TripId id) {
        return new TripEntityId(id.serviceDate(), id.map().provider(), id.map().externalId(), id.tripExternalId());
    }

    public TripId toDomain() {
        return new TripId(new DataSource(provider, mapExternalId), tripExternalId, serviceDate);
    }
}
