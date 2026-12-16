package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.CompactStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CompactStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Builds the statistic of a week, a month or a year from the stored statistics of its days or months, never from
 * incidences. Days that have no statistic are skipped.
 */
@Service
@AllArgsConstructor
public class CompactStatisticService implements CompactStatisticUseCase {

    private final StatisticPort statisticPort;

    @CommandHandler
    @Override
    public Statistic execute(CompactStatisticCommand input) {

        StatisticKey parentKey = input.parentKey();
        Granularity childGranularity = parentKey.granularity().source();
        LocalDate firstDay = parentKey.periodStart();
        LocalDate lastDay = parentKey.granularity().periodEnd(firstDay);

        List<Statistic> children = statisticPort.findAllByTargetAndGranularityBetween(parentKey.target(), childGranularity, firstDay, lastDay);

        Statistic compacted = Statistic.compact(parentKey, children);

        statisticPort.save(compacted);

        return compacted;
    }
}
