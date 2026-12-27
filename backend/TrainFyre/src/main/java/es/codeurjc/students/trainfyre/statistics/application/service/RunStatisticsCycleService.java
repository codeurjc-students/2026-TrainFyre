package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.AssessServiceDaysUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.CompactStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GenerateDayStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CompactStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.GenerateDayStatisticsCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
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

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Generates what is due for every active map, in the time zone of each one. It reviews the last days, which are the
 * ones whose incidences are still stored, and compacts the last week, month and year that are over, so it recovers
 * whatever a previous run missed and can run as often as wanted. After a longer stop it also generates the older days
 * that are missing since the last ones stored. A map that fails is logged and does not stop the others.
 * <p>
 * It also assesses which trips the incidences affect. Once everything is done, the incidences that ended before the days it
 * reviews, and before any day whose trips can still change, are not needed any more, so they are deleted if their provider does
 * not report them either, and so are the dismissed ones that have not been reported for a long time. If a map fails, or the
 * trips cannot be assessed, nothing is deleted until a later run.
 */
@Slf4j
@Service
@AllArgsConstructor
public class RunStatisticsCycleService implements RunStatisticsCycleUseCase {

    private static final int DAYS_TO_REVIEW = 7;
    private static final int DAYS_TO_RECOVER = 31;
    /** The day in progress and the reviewed ones, in the zone of any map. */
    private static final Duration KEPT_AFTER_THE_END = Duration.ofDays(DAYS_TO_REVIEW + 1L);
    private static final Duration KEPT_AFTER_THE_LAST_REPORT = Duration.ofDays(2);
    /** Longer, because a dismissed incidence that is deleted comes back if its provider reports it again after a stop. */
    private static final Duration DISMISSED_KEPT_AFTER_THE_LAST_REPORT = Duration.ofDays(30);
    /** The first one where each day starts. */
    private static final ZoneOffset FIRST_ZONE = ZoneOffset.ofHours(14);
    private static final List<Granularity> COMPACTED = List.of(Granularity.WEEK, Granularity.MONTH, Granularity.YEAR);

    private final TrackedMapPort trackedMapPort;
    private final StatisticPort statisticPort;
    private final IncidencePort incidencePort;
    private final GenerateDayStatisticsUseCase generateDayStatisticsUseCase;
    private final CompactStatisticUseCase compactStatisticUseCase;
    private final AssessServiceDaysUseCase assessServiceDaysUseCase;

    @CommandHandler
    @Override
    public Integer execute(RunStatisticsCycleCommand input) {
        Optional<Instant> endOfTheOldIncidences = assessTrips(input.now());
        int stored = 0;
        List<TrackedMap> maps = trackedMapPort.findAllActive();
        boolean everythingGenerated = !maps.isEmpty();

        for (TrackedMap map : maps) {
            try {
                stored += run(map, input.now().atZone(map.timezone()).toLocalDate());
            } catch (RuntimeException failure) {
                everythingGenerated = false;
                log.error("The statistics of the map {}/{} could not be generated", map.provider(), map.externalId(), failure);
            }
        }

        if (everythingGenerated) endOfTheOldIncidences.ifPresent(end -> deleteOldIncidences(input.now(), end));

        return stored;
    }

    /** Returns until when the incidences that ended are not needed, or empty if the trips could not be assessed. */
    private Optional<Instant> assessTrips(Instant now) {
        Instant end = now.minus(KEPT_AFTER_THE_END);
        try {
            return Optional.of(assessServiceDaysUseCase.execute(now)
                    .map(oldestOpenDay -> oldestOpenDay.atStartOfDay(FIRST_ZONE).toInstant())
                    .filter(start -> start.isBefore(end))
                    .orElse(end));
        } catch (RuntimeException failure) {
            log.error("The trips could not be assessed, so no incidence is deleted", failure);
            return Optional.empty();
        }
    }

    private void deleteOldIncidences(Instant now, Instant end) {
        int deleted = incidencePort.deleteEndedAndNotReportedSince(end, now.minus(KEPT_AFTER_THE_LAST_REPORT));
        if (deleted > 0) log.info("Deleted {} incidences that ended and already have their statistics", deleted);

        int dismissed = incidencePort.deleteDismissedAndNotReportedSince(now.minus(DISMISSED_KEPT_AFTER_THE_LAST_REPORT));
        if (dismissed > 0) log.info("Deleted {} dismissed incidences that are not reported any more", dismissed);
    }

    private int run(TrackedMap map, LocalDate today) {
        int stored = Stream.concat(daysMissing(map, today), daysToReview(today))
                .mapToInt(day -> generateDayStatisticsUseCase.execute(new GenerateDayStatisticsCommand(map.mapId(), day)))
                .sum();

        for (Granularity granularity : COMPACTED) {
            LocalDate start = granularity.lastPeriodOver(today);
            for (StatisticTarget target : targetsOf(map)) {
                stored += compact(new StatisticKey(target, granularity, start));
            }
        }

        return stored;
    }

    private static Stream<LocalDate> daysToReview(LocalDate today) {
        return today.minusDays(DAYS_TO_REVIEW).datesUntil(today);
    }

    /** The days before the reviewed ones that have no statistic although an earlier day has one. */
    private Stream<LocalDate> daysMissing(TrackedMap map, LocalDate today) {
        LocalDate firstReviewed = today.minusDays(DAYS_TO_REVIEW);
        Set<LocalDate> stored = statisticPort.findAllByTargetAndGranularityBetween(
                        new MapTarget(map.mapId()), Granularity.DAY, today.minusDays(DAYS_TO_RECOVER), firstReviewed.minusDays(1))
                .stream()
                .map(statistic -> statistic.key().periodStart())
                .collect(Collectors.toSet());
        if (stored.isEmpty()) return Stream.empty();

        return Stream.iterate(Collections.min(stored), day -> day.isBefore(firstReviewed), day -> day.plusDays(1))
                .filter(day -> !stored.contains(day));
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

    private static List<StatisticTarget> targetsOf(TrackedMap map) {
        List<StatisticTarget> targets = new ArrayList<>();
        targets.add(new MapTarget(map.mapId()));
        for (TrackedLine line : map.lines()) {
            targets.add(new LineTarget(map.mapId(), line.lineId()));
        }

        return targets;
    }
}
