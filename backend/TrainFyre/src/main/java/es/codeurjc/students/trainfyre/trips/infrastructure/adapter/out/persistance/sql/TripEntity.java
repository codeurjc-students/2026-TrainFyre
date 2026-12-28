package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.trips.domain.Call;
import es.codeurjc.students.trainfyre.trips.domain.Progress;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

/**
 * A stored trip. Its stops are JSON, because they are always read and written with it. The departure of the first one is also a
 * column, to order the trips of a day.
 */
@Entity
@Table(name = "trip")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TripEntity {

    @EmbeddedId
    private TripEntityId id;

    @Column(name = "line_external_id", nullable = false)
    private String lineExternalId;

    @Column(name = "headsign")
    private String headsign;

    @Column(name = "departs_at", nullable = false)
    private Instant departsAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "calls", nullable = false)
    private List<PlannedCallJson> calls;

    /** Optimistic locking token; a trip without it is new. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public TripEntity(Trip trip) {
        this.id = TripEntityId.of(trip.getId());
        this.lineExternalId = trip.getLineExternalId();
        this.headsign = trip.getHeadsign();
        this.departsAt = trip.departure();
        this.calls = trip.plannedCalls().stream().map(PlannedCallJson::from).toList();
        this.version = trip.getVersion();
    }

    public Trip toDomain() {
        return Trip.reconstitute(id.toDomain(), version, lineExternalId, headsign, calls.stream().map(call -> Call.of(call.toDomain())).toList(),
                Progress.NONE);
    }
}
