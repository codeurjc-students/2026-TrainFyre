package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.CompactStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GenerateDayStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class RunStatisticsCycleService implements RunStatisticsCycleUseCase {

    private final TrackedMapPort trackedMapPort;
    private final StatisticPort statisticPort;
    private final GenerateDayStatisticsUseCase generateDayStatisticsUseCase;
    private final CompactStatisticUseCase compactStatisticUseCase;

    @CommandHandler
    @Override
    public Integer execute(RunStatisticsCycleCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
