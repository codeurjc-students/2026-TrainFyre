package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticRangeUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticRangeQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

/**
 * Reads which days of a map have a stored statistic; it does not compute anything.
 */
@Service
@AllArgsConstructor
public class GetStatisticRangeService implements GetStatisticRangeUseCase {

    private final StatisticPort statisticPort;

    @Override
    public StatisticRange execute(GetStatisticRangeQuery input) {
        return statisticPort.findDaysOfMap(input.mapId())
                .orElseThrow(() -> new NoSuchElementException("The map has no statistics yet: " + input.mapId()));
    }
}
