package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetPunctualityUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetPunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.PunctualityReport;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Adds up how the trips of a map or a line arrived in the days of a period that are over.
 */
@Service
@AllArgsConstructor
public class GetPunctualityService implements GetPunctualityUseCase {

    private final TrackedMapPort trackedMapPort;
    private final LineServiceDayPort lineServiceDayPort;

    @Override
    public PunctualityReport execute(GetPunctualityQuery input) {
        StatisticKey key = input.key();
        TrackedMap map = trackedMapPort.findById(mapIdOf(key))
                .filter(TrackedMap::active)
                .orElseThrow(() -> new NoSuchElementException("No active tracked map with id " + mapIdOf(key)));
        LocalDate lastDay = key.lastDayOver(LocalDate.ofInstant(input.now(), map.timezone()));
        List<LineServiceDay> days = lineServiceDayPort.findAllBetween(
                map.provider(), map.externalId(), linesOf(key, map), key.periodStart(), lastDay);

        return PunctualityReport.of(key, days, map.timezone());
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
