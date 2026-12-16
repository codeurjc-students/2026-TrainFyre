package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GenerateDayStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.GenerateDayStatisticsCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class GenerateDayStatisticsService implements GenerateDayStatisticsUseCase {

    private final TrackedMapPort trackedMapPort;
    private final IncidencePort incidencePort;
    private final StatisticPort statisticPort;

    @CommandHandler
    @Override
    public Integer execute(GenerateDayStatisticsCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
