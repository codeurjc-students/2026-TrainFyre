package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.CreateStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;

@AllArgsConstructor
public class CreateStatisticService implements CreateStatisticUseCase {

    private final StatisticPort statisticPort;

    @CommandHandler
    @Override
    public Statistic execute(CreateStatisticCommand input) {

        Statistic statistic = new Statistic(input.key(), input.metrics());

        statisticPort.save(statistic);

        return statistic;
    }
}
