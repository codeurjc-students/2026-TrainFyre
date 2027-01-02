package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetDailyStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetLineStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticRangeUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetDailyStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticRangeQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLineStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response.StatisticRangeResponse;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response.StatisticResponse;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Reads statistics. They are only computed by the system, so there is no way to create or change one here.
 */
@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/statistics")
public class StatisticController {

    private final GetStatisticUseCase getStatisticUseCase;
    private final GetLineStatisticsUseCase getLineStatisticsUseCase;
    private final GetStatisticRangeUseCase getStatisticRangeUseCase;
    private final GetDailyStatisticsUseCase getDailyStatisticsUseCase;

    /** The first and the last day that a map has statistics of; not found while it has none. */
    @GetMapping("/range")
    public StatisticRangeResponse getStatisticRange(@RequestParam("mapId") UUID mapId) {
        return StatisticRangeResponse.from(getStatisticRangeUseCase.execute(new GetStatisticRangeQuery(mapId)));
    }

    /**
     * The statistics of every line of a map for the period of the granularity that contains {@code date}. A period
     * without statistics gives an empty list.
     */
    @GetMapping("/lines")
    public List<StatisticResponse> getLineStatistics(
            @RequestParam("mapId") UUID mapId,
            @RequestParam("granularity") Granularity granularity,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return getLineStatisticsUseCase.execute(new GetLineStatisticsQuery(mapId, granularity, date))
                .stream()
                .map(StatisticResponse::from)
                .toList();
    }

    /**
     * The statistic of a map, or of one of its lines if {@code lineId} is given, for the period of the granularity that
     * contains {@code date}: any day of a month gives that month.
     */
    @GetMapping
    public StatisticResponse getStatistic(
            @RequestParam("mapId") UUID mapId,
            @RequestParam(value = "lineId", required = false) Long lineId,
            @RequestParam("granularity") Granularity granularity,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return StatisticResponse.from(getStatisticUseCase.execute(
                new GetStatisticQuery(new StatisticKey(targetOf(mapId, lineId), granularity, date))));
    }

    /**
     * The statistic of each day of the period of the granularity that contains {@code date}, from the first day to the
     * last, for a map or for one of its lines if {@code lineId} is given. A day without a statistic is left out.
     */
    @GetMapping("/days")
    public List<StatisticResponse> getDailyStatistics(
            @RequestParam("mapId") UUID mapId,
            @RequestParam(value = "lineId", required = false) Long lineId,
            @RequestParam("granularity") Granularity granularity,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return getDailyStatisticsUseCase.execute(
                        new GetDailyStatisticsQuery(new StatisticKey(targetOf(mapId, lineId), granularity, date)))
                .stream()
                .map(StatisticResponse::from)
                .toList();
    }

    private static StatisticTarget targetOf(UUID mapId, Long lineId) {
        return lineId == null ? new MapTarget(mapId) : new LineTarget(mapId, lineId);
    }
}
