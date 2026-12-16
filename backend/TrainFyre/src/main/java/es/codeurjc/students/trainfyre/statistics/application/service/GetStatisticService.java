package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class GetStatisticService implements GetStatisticUseCase {

    private final StatisticPort statisticPort;

    @Override
    public Statistic execute(GetStatisticQuery input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
