package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.CompactStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GenerateDayStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CompactStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.GenerateDayStatisticsCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Generates what is due for every active map, in the time zone of each one. It reviews the last days, which are the
 * ones whose incidences are still stored, and compacts the last week, month and year that are over, so it recovers
 * whatever a previous run missed and can run as often as wanted. A map that fails is logged and does not stop the
 * others.
 */
@Slf4j
@Service
@AllArgsConstructor
public class RunStatisticsCycleService implements RunStatisticsCycleUseCase {

    private static final int DAYS_TO_REVIEW = 7;
    private static final List<Granularity> COMPACTED = List.of(Granularity.WEEK, Granularity.MONTH, Granularity.YEAR);

    private final TrackedMapPort trackedMapPort;
    private final StatisticPort statisticPort;
    private final GenerateDayStatisticsUseCase generateDayStatisticsUseCase;
    private final CompactStatisticUseCase compactStatisticUseCase;

    @CommandHandler
    @Override
    public Integer execute(RunStatisticsCycleCommand input) {
        int stored = 0;

        for (TrackedMap map : trackedMapPort.findAllActive()) {
            try {
                stored += run(map, input.now().atZone(map.timezone()).toLocalDate());
            } catch (RuntimeException failure) {
                log.error("The statistics of the map {}/{} could not be generated", map.provider(), map.externalId(), failure);
            }
        }

        return stored;
    }

    private int run(TrackedMap map, LocalDate today) {
        int stored = IntStream.rangeClosed(1, DAYS_TO_REVIEW)
                .map(daysBack -> generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(map.mapId(), today.minusDays(daysBack))))
                .sum();

        for (Granularity granularity : COMPACTED) {
            LocalDate start = lastPeriodOver(granularity, today);
            for (StatisticTarget target : targetsOf(map)) {
                stored += compact(new StatisticKey(target, granularity, start));
            }
        }

        return stored;
    }

    private int compact(StatisticKey key) {
        if (statisticPort.existsByKey(key)) return 0;

        Granularity granularity = key.granularity();
        if (statisticPort.findAllByTargetAndGranularityBetween(
                key.target(), granularity.source(), key.periodStart(), granularity.periodEnd(key.periodStart())).isEmpty()) {
            return 0;
        }

        compactStatisticUseCase.execute(new CompactStatisticCommand(key));

        return 1;
    }

    private static LocalDate lastPeriodOver(Granularity granularity, LocalDate today) {
        LocalDate start = granularity.periodStart(today.minusDays(1));

        return granularity.periodEnd(start).isBefore(today) ? start : granularity.periodStart(start.minusDays(1));
    }

    private static List<StatisticTarget> targetsOf(TrackedMap map) {
        List<StatisticTarget> targets = new ArrayList<>();
        targets.add(new MapTarget(map.mapId()));
        for (TrackedLine line : map.lines()) {
            targets.add(new LineTarget(map.mapId(), line.lineId()));
        }

        return targets;
    }
}
