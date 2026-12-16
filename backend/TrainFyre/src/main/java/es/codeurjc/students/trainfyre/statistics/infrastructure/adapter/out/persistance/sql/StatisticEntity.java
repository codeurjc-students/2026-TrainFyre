package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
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

    /** The line id stored for a statistic of a whole map, which has no line. */
    private static final Long WHOLE_MAP_LINE_ID = 0L;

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
        IncidenceMetrics metrics = statistic.metrics();

        this.id = idOf(statistic.key());
        this.incidenceCount = metrics.incidenceCount();
        this.countBySeverity = metrics.countBySeverity();
        this.countByCause = metrics.countByCause();
        this.countByStartHour = metrics.countByStartHour();
        this.countByWeekday = metrics.countByWeekday();
        this.lastingIncidenceCount = metrics.lastingIncidenceCount();
        this.totalDuration = metrics.totalDuration();
        this.longestIncidence = metrics.longestIncidence();
        this.affectedTime = metrics.affectedTime();
    }

    public Statistic toDomain() {
        return new Statistic(
                new StatisticKey(targetOf(id), id.getGranularity(), id.getPeriodStart()),
                new IncidenceMetrics(
                        incidenceCount,
                        countBySeverity,
                        countByCause,
                        countByStartHour,
                        countByWeekday,
                        lastingIncidenceCount,
                        totalDuration,
                        longestIncidence,
                        affectedTime));
    }

    private static StatisticEntityId idOf(StatisticKey key) {
        return switch (key.target()) {
            case MapTarget map -> new StatisticEntityId(
                    StatisticTargetType.MAP, map.mapId(), WHOLE_MAP_LINE_ID, key.granularity(), key.periodStart());
            case LineTarget line -> new StatisticEntityId(
                    StatisticTargetType.LINE, line.mapId(), line.lineId(), key.granularity(), key.periodStart());
        };
    }

    private static StatisticTarget targetOf(StatisticEntityId id) {
        return switch (id.getTargetType()) {
            case MAP -> new MapTarget(id.getMapId());
            case LINE -> new LineTarget(id.getMapId(), id.getLineId());
        };
    }

    /** A statistic is only inserted, so every entity that is saved is new. */
    @Override
    public boolean isNew() {
        return true;
    }
}
