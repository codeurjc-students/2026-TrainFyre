package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetDailyStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetDailyStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Reads the statistics of the days of a period that were stored earlier; it does not compute anything.
 */
@Service
@AllArgsConstructor
public class GetDailyStatisticsService implements GetDailyStatisticsUseCase {

    private final StatisticPort statisticPort;

    @Override
    public List<Statistic> execute(GetDailyStatisticsQuery input) {
        StatisticKey period = input.period();
        LocalDate firstDay = period.periodStart();
        LocalDate lastDay = period.granularity().periodEnd(firstDay);

        return statisticPort.findAllByTargetAndGranularityBetween(period.target(), Granularity.DAY, firstDay, lastDay)
                .stream()
                .sorted(Comparator.comparing(statistic -> statistic.key().periodStart()))
                .toList();
    }
}
