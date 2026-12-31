package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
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

import java.util.List;

/**
 * A stored service day. Its trips, and the hours that replace them once it is compacted, are JSON, because they are always read
 * and written with it.
 */
@Entity
@Table(name = "line_service_day")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LineServiceDayEntity {

    @EmbeddedId
    private LineServiceDayEntityId id;

    @Column(name = "compacted", nullable = false)
    private boolean compacted;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "trips", nullable = false)
    private List<ServedTripJson> trips;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "hours", nullable = false)
    private List<ServiceHourJson> hours;

    /** Whether it is known how any of its trips went, to not read the days when nothing is known. */
    @Column(name = "known_trips", nullable = false)
    private boolean knownTrips;

    /** Optimistic locking token; a day without it is new. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public LineServiceDayEntity(LineServiceDay day) {
        this.id = LineServiceDayEntityId.of(day.getId());
        this.compacted = day.isCompacted();
        this.trips = day.getTrips().stream().map(ServedTripJson::from).toList();
        this.hours = day.getHours().stream().map(ServiceHourJson::from).toList();
        this.knownTrips = day.hasKnownTrips();
        this.version = day.getVersion();
    }

    public LineServiceDay toDomain() {
        return LineServiceDay.reconstitute(id.toDomain(), version, compacted,
                trips.stream().map(ServedTripJson::toDomain).toList(),
                hours.stream().map(ServiceHourJson::toDomain).toList());
    }
}
