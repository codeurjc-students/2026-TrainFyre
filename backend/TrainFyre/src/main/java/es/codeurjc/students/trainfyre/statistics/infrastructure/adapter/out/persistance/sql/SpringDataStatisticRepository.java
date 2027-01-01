package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataStatisticRepository extends JpaRepository<StatisticEntity, StatisticEntityId> {

    List<StatisticEntity> findAllByIdTargetTypeAndIdMapIdAndIdGranularityAndIdPeriodStart(
            StatisticTargetType targetType, UUID mapId, Granularity granularity, LocalDate periodStart);

    @Query("""
        SELECT s
        FROM StatisticEntity s
        WHERE s.id.targetType = :targetType
          AND s.id.mapId = :mapId
          AND s.id.lineId = :lineId
          AND s.id.granularity = :granularity
          AND s.id.periodStart BETWEEN :from AND :to
    """)
    List<StatisticEntity> findAllByTargetAndGranularityBetween(
            @Param("targetType") StatisticTargetType targetType,
            @Param("mapId") UUID mapId,
            @Param("lineId") Long lineId,
            @Param("granularity") Granularity granularity,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    /** Only the keys, without the metrics, which are the heavy part. */
    @Query("""
        SELECT s.id
        FROM StatisticEntity s
        WHERE s.id.mapId = :mapId
          AND s.id.granularity = :granularity
          AND s.id.periodStart BETWEEN :from AND :to
    """)
    List<StatisticEntityId> findIdsOfMapBetween(
            @Param("mapId") UUID mapId,
            @Param("granularity") Granularity granularity,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
        SELECT new es.codeurjc.students.trainfyre.statistics.domain.StatisticRange(MIN(s.id.periodStart), MAX(s.id.periodStart))
        FROM StatisticEntity s
        WHERE s.id.targetType = :targetType
          AND s.id.mapId = :mapId
          AND s.id.granularity = :granularity
        GROUP BY s.id.mapId
    """)
    Optional<StatisticRange> findDays(
            @Param("targetType") StatisticTargetType targetType,
            @Param("mapId") UUID mapId,
            @Param("granularity") Granularity granularity);
}
