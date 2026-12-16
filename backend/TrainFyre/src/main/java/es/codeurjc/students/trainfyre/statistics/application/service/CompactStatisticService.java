package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.CompactStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CompactStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;

@AllArgsConstructor
public class CompactStatisticService implements CompactStatisticUseCase {

    private final StatisticPort statisticPort;

    @CommandHandler
    @Override
    public Statistic execute(CompactStatisticCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
