package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetLinePunctualityUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLinePunctualityQuery;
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
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/**
 * Adds up how the trips of each line of a map arrived in the days of a period that are over.
 */
@Service
@AllArgsConstructor
public class GetLinePunctualityService implements GetLinePunctualityUseCase {

    private final TrackedMapPort trackedMapPort;
    private final LineServiceDayPort lineServiceDayPort;

    @Override
    public List<PunctualityReport> execute(GetLinePunctualityQuery input) {
        TrackedMap map = trackedMapPort.findById(input.mapId())
                .filter(TrackedMap::active)
                .orElseThrow(() -> new NoSuchElementException("No active tracked map with id " + input.mapId()));
        StatisticKey period = new StatisticKey(new MapTarget(map.mapId()), input.granularity(), input.date());
        List<String> lines = map.lines().stream().map(TrackedLine::externalId).toList();
        Map<String, List<LineServiceDay>> daysByLine = lineServiceDayPort.findAllBetween(map.provider(), map.externalId(), lines,
                        period.periodStart(), period.lastDayOver(LocalDate.ofInstant(input.now(), map.timezone())))
                .stream().collect(Collectors.groupingBy(day -> day.getId().lineExternalId()));

        return map.lines().stream()
                .map(line -> PunctualityReport.of(
                        new StatisticKey(new LineTarget(map.mapId(), line.lineId()), input.granularity(), input.date()),
                        daysByLine.getOrDefault(line.externalId(), List.of()), map.timezone()))
                .toList();
    }
}
