package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetLineStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLineStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class GetLineStatisticsService implements GetLineStatisticsUseCase {

    private final StatisticPort statisticPort;

    @Override
    public List<Statistic> execute(GetLineStatisticsQuery input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
