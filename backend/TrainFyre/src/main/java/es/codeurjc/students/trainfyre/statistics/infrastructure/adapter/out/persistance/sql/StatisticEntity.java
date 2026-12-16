package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "statistic")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StatisticEntity implements Persistable<StatisticEntityId> {

    @EmbeddedId
    private StatisticEntityId id;

    @Column(name = "incidence_count", nullable = false)
    private int incidenceCount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "count_by_severity", nullable = false)
    private Map<Severity, Integer> countBySeverity;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "count_by_cause", nullable = false)
    private Map<Cause, Integer> countByCause;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "count_by_start_hour", nullable = false)
    private List<Integer> countByStartHour;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "count_by_weekday", nullable = false)
    private List<Integer> countByWeekday;

    @Column(name = "lasting_incidence_count", nullable = false)
    private int lastingIncidenceCount;

    @Column(name = "total_duration", nullable = false)
    private Duration totalDuration;

    @Column(name = "longest_incidence", nullable = false)
    private Duration longestIncidence;

    @Column(name = "affected_time", nullable = false)
    private Duration affectedTime;

    public StatisticEntity(Statistic statistic) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public Statistic toDomain() {
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** A statistic is only inserted, so every entity that is saved is new. */
    @Override
    public boolean isNew() {
        return true;
    }
}
