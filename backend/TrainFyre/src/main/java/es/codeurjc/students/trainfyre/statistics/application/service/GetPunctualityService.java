package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.common.SharedAnswers;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetPunctualityUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetPunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.PunctualityReport;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Adds up how the trips of a map or a line arrived in the days of a period that are over. Those days hardly change, so each sum
 * is shared for some minutes, until another day is over.
 */
@Service
@RequiredArgsConstructor
public class GetPunctualityService implements GetPunctualityUseCase {

    private static final Duration MAX_AGE = Duration.ofMinutes(10);
    private static final int MAX_REPORTS = 1000;

    private final TrackedMapPort trackedMapPort;
    private final LineServiceDayPort lineServiceDayPort;
    private final SharedAnswers<Sum, PunctualityReport> sums = new SharedAnswers<>(MAX_AGE, MAX_REPORTS);

    @Override
    public PunctualityReport execute(GetPunctualityQuery input) {
        StatisticKey key = input.key();
        TrackedMap map = trackedMapPort.findById(mapIdOf(key))
                .filter(TrackedMap::active)
                .orElseThrow(() -> new NoSuchElementException("No active tracked map with id " + mapIdOf(key)));
        LocalDate lastDay = key.lastDayOver(LocalDate.ofInstant(input.now(), map.timezone()));
        return sums.get(new Sum(key, lastDay), input.now(), () -> PunctualityReport.of(key, lineServiceDayPort.findAllBetween(
                map.source(), linesOf(key, map), key.periodStart(), lastDay), map.timezone()));
    }

    private record Sum(StatisticKey key, LocalDate lastDay) {
    }

    private static UUID mapIdOf(StatisticKey key) {
        return switch (key.target()) {
            case MapTarget map -> map.mapId();
            case LineTarget line -> line.mapId();
        };
    }

    private static List<String> linesOf(StatisticKey key, TrackedMap map) {
        return switch (key.target()) {
            case MapTarget _ -> map.lines().stream().map(TrackedLine::externalId).toList();
            case LineTarget line -> List.of(map.externalIdOf(line.lineId())
                    .orElseThrow(() -> new NoSuchElementException("The map has no line with id " + line.lineId())));
        };
    }
}
