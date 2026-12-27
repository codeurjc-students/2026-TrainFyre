package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GenerateDayStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.GenerateDayStatisticsCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceDetails;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetricsCalculator;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Computes the statistics of a day of a map from the stored incidences: one for the whole map, where every incidence
 * of the map counts once, and one for each line, where an incidence counts in every line it affects. Incidences that
 * mention a line the map does not have are kept in the statistic of the map and logged, but no line gets them.
 * The days that already have a statistic are not computed again.
 */
@Slf4j
@Service
@AllArgsConstructor
public class GenerateDayStatisticsService implements GenerateDayStatisticsUseCase {

    private final TrackedMapPort trackedMapPort;
    private final IncidencePort incidencePort;
    private final StatisticPort statisticPort;

    @CommandHandler
    @Override
    public Integer execute(GenerateDayStatisticsCommand input) {
        TrackedMap map = trackedMapPort.findById(input.mapId())
                .filter(TrackedMap::active)
                .orElseThrow(() -> new NoSuchElementException("No active tracked map with id " + input.mapId()));
        LocalDate day = input.day();
        List<IncidenceDetails> incidences = incidencePort
                .findAllByMapStartingBefore(map.provider(), map.externalId(), day.plusDays(1).atStartOfDay(map.timezone()))
                .stream()
                .map(ReportedIncidence::details)
                .toList();
        logUntrackedLines(map, incidences);

        int stored = store(new MapTarget(map.mapId()), incidences, day, map.timezone());
        for (TrackedLine line : map.lines()) {
            stored += store(new LineTarget(map.mapId(), line.lineId()), affecting(incidences, line), day, map.timezone());
        }

        return stored;
    }

    private int store(StatisticTarget target, List<IncidenceDetails> incidences, LocalDate day, ZoneId zone) {
        StatisticKey key = new StatisticKey(target, Granularity.DAY, day);
        if (statisticPort.existsByKey(key)) return 0;

        statisticPort.save(new Statistic(key, IncidenceMetricsCalculator.calculate(incidences, day, zone)));

        return 1;
    }

    private static List<IncidenceDetails> affecting(List<IncidenceDetails> incidences, TrackedLine line) {
        return incidences.stream()
                .filter(incidence -> incidence.affectedNetwork().lineExternalIds().contains(line.externalId()))
                .toList();
    }

    private static void logUntrackedLines(TrackedMap map, List<IncidenceDetails> incidences) {
        Set<String> tracked = map.lines().stream().map(TrackedLine::externalId).collect(Collectors.toSet());
        Set<String> untracked = incidences.stream()
                .flatMap(incidence -> incidence.affectedNetwork().lineExternalIds().stream())
                .filter(externalId -> !tracked.contains(externalId))
                .collect(Collectors.toSet());

        if (!untracked.isEmpty()) {
            log.warn("The incidences of the map {}/{} mention lines that are not tracked: {}", map.provider(), map.externalId(), untracked);
        }
    }
}
