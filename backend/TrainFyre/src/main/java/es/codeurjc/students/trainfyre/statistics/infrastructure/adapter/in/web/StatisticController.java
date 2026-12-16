package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/statistics")
public class StatisticController {

    private final GetStatisticUseCase getStatisticUseCase;
}
