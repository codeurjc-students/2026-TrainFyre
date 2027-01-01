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
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Computes the statistics of a day of a map from the stored incidences: one for the whole map, where every incidence
 * of the map counts once, and one for each line, where an incidence counts in every line it affects. Incidences that
 * mention a line the map does not have are kept in the statistic of the map and logged, but no line gets them.
 * A statistic that is already stored is not computed again, and if all of them are the incidences are not even read.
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
        List<StatisticTarget> missing = missingTargets(map, day);
        if (missing.isEmpty()) return 0;

        List<IncidenceDetails> incidences = incidencePort
                .findAllByMapStartingBefore(map.provider(), map.externalId(), day.plusDays(1).atStartOfDay(map.timezone()))
                .stream()
                .map(ReportedIncidence::details)
                .toList();
        logUntrackedLines(map, incidences);

        missing.forEach(target -> statisticPort.save(new Statistic(
                new StatisticKey(target, Granularity.DAY, day),
                IncidenceMetricsCalculator.calculate(affecting(incidences, map, target), day, map.timezone()))));

        return missing.size();
    }

    private List<StatisticTarget> missingTargets(TrackedMap map, LocalDate day) {
        Set<StatisticTarget> stored = statisticPort.findTargetsBetween(map.mapId(), Granularity.DAY, day, day);

        return map.targets().stream().filter(target -> !stored.contains(target)).toList();
    }

    private static List<IncidenceDetails> affecting(List<IncidenceDetails> incidences, TrackedMap map, StatisticTarget target) {
        return switch (target) {
            case MapTarget _ -> incidences;
            case LineTarget line -> {
                String externalId = map.externalIdOf(line.lineId()).orElseThrow();
                yield incidences.stream()
                        .filter(incidence -> incidence.affectedNetwork().lineExternalIds().contains(externalId))
                        .toList();
            }
        };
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
