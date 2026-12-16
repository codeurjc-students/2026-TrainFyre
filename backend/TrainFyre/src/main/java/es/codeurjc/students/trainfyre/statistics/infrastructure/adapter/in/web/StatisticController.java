package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response.StatisticResponse;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/statistics")
public class StatisticController {

    private final GetStatisticUseCase getStatisticUseCase;

    @GetMapping
    public StatisticResponse getStatistic(
            @RequestParam("mapId") UUID mapId,
            @RequestParam(value = "lineId", required = false) Long lineId,
            @RequestParam("granularity") Granularity granularity,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
