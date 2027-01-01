package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

/**
 * The composite primary key of a stored statistic. A whole map has line id 0, which the target type tells from the
 * line with that id.
 */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class StatisticEntityId implements Serializable {

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false)
    private StatisticTargetType targetType;

    @Column(name = "map_id", nullable = false)
    private UUID mapId;

    @Column(name = "line_id", nullable = false)
    private Long lineId;

    @Enumerated(EnumType.STRING)
    @Column(name = "granularity", nullable = false)
    private Granularity granularity;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    /** The line id stored for a statistic of a whole map, which has no line. */
    private static final Long WHOLE_MAP_LINE_ID = 0L;

    public static StatisticEntityId of(StatisticKey key) {
        return switch (key.target()) {
            case MapTarget map -> new StatisticEntityId(
                    StatisticTargetType.MAP, map.mapId(), WHOLE_MAP_LINE_ID, key.granularity(), key.periodStart());
            case LineTarget line -> new StatisticEntityId(
                    StatisticTargetType.LINE, line.mapId(), line.lineId(), key.granularity(), key.periodStart());
        };
    }

    public StatisticTarget target() {
        return switch (targetType) {
            case MAP -> new MapTarget(mapId);
            case LINE -> new LineTarget(mapId, lineId);
        };
    }
}
