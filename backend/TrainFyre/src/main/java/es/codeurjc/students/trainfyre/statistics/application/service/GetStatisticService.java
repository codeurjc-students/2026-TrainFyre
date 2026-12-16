package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import lombok.AllArgsConstructor;

/**
 * Reads a statistic that was stored earlier; it does not compute anything.
 */
@AllArgsConstructor
public class GetStatisticService implements GetStatisticUseCase {

    private final StatisticPort statisticPort;

    @Override
    public Statistic execute(GetStatisticQuery input) {
        return statisticPort.findById(input.key(), Statistic.class);
    }
}
