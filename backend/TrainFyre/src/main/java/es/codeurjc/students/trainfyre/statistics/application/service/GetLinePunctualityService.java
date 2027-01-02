package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.common.SharedAnswers;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/**
 * Adds up how the trips of each line of a map arrived in the days of a period that are over. As in
 * {@link GetPunctualityService}, the sums are shared for some minutes.
 */
@Service
@RequiredArgsConstructor
public class GetLinePunctualityService implements GetLinePunctualityUseCase {

    private static final Duration MAX_AGE = Duration.ofMinutes(10);
    /** Each one has a report for each line of the map. */
    private static final int MAX_PERIODS = 100;

    private final TrackedMapPort trackedMapPort;
    private final LineServiceDayPort lineServiceDayPort;
    private final SharedAnswers<Sum, List<PunctualityReport>> sums = new SharedAnswers<>(MAX_AGE, MAX_PERIODS);

    @Override
    public List<PunctualityReport> execute(GetLinePunctualityQuery input) {
        TrackedMap map = trackedMapPort.findById(input.mapId())
                .filter(TrackedMap::active)
                .orElseThrow(() -> new NoSuchElementException("No active tracked map with id " + input.mapId()));
        StatisticKey period = new StatisticKey(new MapTarget(map.mapId()), input.granularity(), input.date());
        LocalDate lastDay = period.lastDayOver(LocalDate.ofInstant(input.now(), map.timezone()));

        return sums.get(new Sum(period, lastDay), input.now(), () -> reportsOf(map, period, lastDay));
    }

    private record Sum(StatisticKey period, LocalDate lastDay) {
    }

    private List<PunctualityReport> reportsOf(TrackedMap map, StatisticKey period, LocalDate lastDay) {
        List<String> lines = map.lines().stream().map(TrackedLine::externalId).toList();
        Map<String, List<LineServiceDay>> daysByLine = lineServiceDayPort.findAllBetween(map.source(), lines, period.periodStart(), lastDay)
                .stream().collect(Collectors.groupingBy(day -> day.getId().line().externalId()));

        return map.lines().stream()
                .map(line -> PunctualityReport.of(
                        new StatisticKey(new LineTarget(map.mapId(), line.lineId()), period.granularity(), period.periodStart()),
                        daysByLine.getOrDefault(line.externalId(), List.of()), map.timezone()))
                .toList();
    }
}
