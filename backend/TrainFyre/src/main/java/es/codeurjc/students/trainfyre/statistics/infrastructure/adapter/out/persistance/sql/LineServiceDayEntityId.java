package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

/** The composite primary key of a stored service day. */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LineServiceDayEntityId implements Serializable {

    @Column(name = "provider", nullable = false)
    private String provider;

    @Column(name = "map_external_id", nullable = false)
    private String mapExternalId;

    @Column(name = "line_external_id", nullable = false)
    private String lineExternalId;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    public static LineServiceDayEntityId of(LineServiceDayId id) {
        return new LineServiceDayEntityId(
                id.line().map().provider(), id.line().map().externalId(), id.line().externalId(), id.serviceDate());
    }

    public LineServiceDayId toDomain() {
        return new LineServiceDayId(new LineSource(new DataSource(provider, mapExternalId), lineExternalId), serviceDate);
    }
}
