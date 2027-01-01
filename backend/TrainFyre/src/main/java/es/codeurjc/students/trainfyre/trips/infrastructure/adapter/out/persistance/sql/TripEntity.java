package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.trips.domain.GeoPoint;
import es.codeurjc.students.trainfyre.trips.domain.Progress;
import es.codeurjc.students.trainfyre.trips.domain.Sighting;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.VehicleStatus;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OptimisticLock;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * A stored trip. Its stops are JSON, because they are always read and written with it. The departure of the first one is also a
 * column, to order the trips of a day.
 * <p>
 * Where its vehicle was seen changes several times a minute, so it has its own columns: only the ones that change are written, and
 * they do not change the version, so a reading does not collide with a timetable.
 */
@Entity
@Table(name = "trip")
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TripEntity {

    /** The current stop that is stored for a trip without one. */
    private static final int UNSEEN = -1;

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
    private List<CallJson> calls;

    @Column(name = "cancelled", nullable = false)
    private boolean cancelled;

    @Column(name = "has_left", nullable = false)
    private boolean left;

    @OptimisticLock(excluded = true)
    @Column(name = "current_call", nullable = false)
    private int currentCall;

    @OptimisticLock(excluded = true)
    @Column(name = "seen_at")
    private Instant seenAt;

    @Enumerated(EnumType.STRING)
    @OptimisticLock(excluded = true)
    @Column(name = "seen_status")
    private VehicleStatus seenStatus;

    @OptimisticLock(excluded = true)
    @Column(name = "seen_stop")
    private String seenStop;

    @OptimisticLock(excluded = true)
    @Column(name = "seen_latitude")
    private Double seenLatitude;

    @OptimisticLock(excluded = true)
    @Column(name = "seen_longitude")
    private Double seenLongitude;

    @OptimisticLock(excluded = true)
    @Column(name = "seen_platform")
    private String seenPlatform;

    @OptimisticLock(excluded = true)
    @Column(name = "still_since")
    private Instant stillSince;

    @Column(name = "detail_kept", nullable = false)
    private boolean detailKept;

    /** Optimistic locking token; a trip without it is new. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public TripEntity(Trip trip) {
        this.id = TripEntityId.of(trip.getId());
        this.lineExternalId = trip.getLineExternalId();
        this.headsign = trip.getHeadsign();
        this.departsAt = trip.departure();
        this.calls = trip.getCalls().stream().map(CallJson::from).toList();
        this.version = trip.getVersion();
        this.detailKept = trip.isDetailKept();
        this.cancelled = trip.getProgress().cancelled();
        this.left = trip.getProgress().left();
        this.currentCall = Objects.requireNonNullElse(trip.getProgress().currentCall(), UNSEEN);
        this.stillSince = trip.getProgress().stillSince();
        if (trip.getProgress().lastSighting() != null) setLastSighting(trip.getProgress().lastSighting());
    }

    private void setLastSighting(Sighting sighting) {
        this.seenAt = sighting.seenAt();
        this.seenStatus = sighting.status();
        this.seenStop = sighting.stopExternalId();
        this.seenPlatform = sighting.platform();
        if (sighting.location() != null) {
            this.seenLatitude = sighting.location().latitude();
            this.seenLongitude = sighting.location().longitude();
        }
    }

    public Trip toDomain() {
        return Trip.reconstitute(id.toDomain(), version, lineExternalId, headsign, calls.stream().map(CallJson::toDomain).toList(),
                new Progress(cancelled, left, currentCall == UNSEEN ? null : currentCall, seenAt == null ? null : lastSighting(), stillSince), detailKept);
    }

    private Sighting lastSighting() {
        GeoPoint location = seenLatitude == null ? null : new GeoPoint(seenLatitude, seenLongitude);

        return new Sighting(seenAt, seenStatus, seenStop, location, seenPlatform);
    }
}
