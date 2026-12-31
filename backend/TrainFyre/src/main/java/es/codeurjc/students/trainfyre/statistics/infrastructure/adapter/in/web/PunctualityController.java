package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetLinePunctualityUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetPunctualityUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLinePunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetPunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response.PunctualityResponse;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Tells how the trips of a map or a line arrived. The period is the one of the granularity that contains {@code date}, and only
 * its days that are over count.
 */
@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/statistics/punctuality")
public class PunctualityController {

    private final GetPunctualityUseCase getPunctualityUseCase;
    private final GetLinePunctualityUseCase getLinePunctualityUseCase;
    private final Clock clock;

    /** The punctuality of a map, or of one of its lines if {@code lineId} is given. */
    @GetMapping
    public PunctualityResponse getPunctuality(
            @RequestParam("mapId") UUID mapId,
            @RequestParam(value = "lineId", required = false) Long lineId,
            @RequestParam("granularity") Granularity granularity,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        StatisticTarget target = lineId == null ? new MapTarget(mapId) : new LineTarget(mapId, lineId);

        return PunctualityResponse.from(getPunctualityUseCase.execute(
                new GetPunctualityQuery(new StatisticKey(target, granularity, date), clock.instant())));
    }

    /** The punctuality of every line of a map, also of the ones without trips. */
    @GetMapping("/lines")
    public List<PunctualityResponse> getLinePunctuality(
            @RequestParam("mapId") UUID mapId,
            @RequestParam("granularity") Granularity granularity,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return getLinePunctualityUseCase.execute(new GetLinePunctualityQuery(mapId, granularity, date, clock.instant()))
                .stream()
                .map(PunctualityResponse::from)
                .toList();
    }
}
